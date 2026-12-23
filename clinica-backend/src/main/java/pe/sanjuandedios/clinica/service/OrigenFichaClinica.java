package pe.sanjuandedios.clinica.service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import pe.sanjuandedios.clinica.clinicadb.ClinicaPaciente;
import pe.sanjuandedios.clinica.clinicadb.ClinicaPacienteRepository;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.domain.Especialidad;
import pe.sanjuandedios.clinica.domain.Paciente;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.dto.PacienteDTO;
import pe.sanjuandedios.clinica.dto.PacienteDTO.ApoderadoDTO;
import pe.sanjuandedios.clinica.repository.EspecialidadRepository;
import pe.sanjuandedios.clinica.repository.PacienteRepository;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;

/**
 * Modo clínica: los pacientes salen de la base de la clínica (solo lectura) y se copian a {@code tea_paciente} cuando
 * aparecen en la agenda del profesional (o, como respaldo, al crear su ficha). El profesional se crea desde los datos
 * de su login. El módulo nunca escribe en la clínica.
 */
@Component
@ClinicaHabilitada
@RequiredArgsConstructor
@Slf4j
public class OrigenFichaClinica implements OrigenFicha {

    private final ClinicaPacienteRepository clinica;
    private final PacienteRepository pacienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final EspecialidadRepository especialidadRepository;
    private final PlatformTransactionManager transacciones;

    @Override
    public void registrarAgenda(UsuarioAutenticado usuario, Collection<String> pacienteIds) {
        try {
            if (usuario != null && usuario.tieneProfesional() && !profesionalRepository.existsById(usuario.getProfesionalId())) {
                copiar("profesional " + usuario.getProfesionalId(),
                        () -> profesionalRepository.existsById(usuario.getProfesionalId()),
                        () -> crearProfesional(usuario));
            }
            if (pacienteIds == null || pacienteIds.isEmpty()) {
                return;
            }
            Set<String> existentes = pacienteRepository.findAllById(pacienteIds).stream()
                    .map(Paciente::getId).collect(Collectors.toSet());
            // Los que faltan se leen de la clínica en una sola consulta, no uno por uno.
            List<Integer> faltan = pacienteIds.stream().filter(id -> !existentes.contains(id)).map(Integer::valueOf).toList();
            for (ClinicaPaciente p : clinica.buscarVarios(faltan)) {
                String id = String.valueOf(p.personaCod());
                copiar("paciente " + id, () -> pacienteRepository.existsById(id), () -> guardar(p));
            }
        } catch (RuntimeException e) {
            // La agenda debe cargar aunque no se pueda revisar qué falta copiar; solo se registra el tipo de error.
            log.warn("No se pudo revisar qué copiar de la agenda al módulo ({}).", e.getClass().getSimpleName());
        }
    }

    /** Una copia por transacción propia: si una falla, las demás y la agenda siguen. */
    private void copiar(String que, BooleanSupplier yaExiste, Runnable crear) {
        try {
            TransactionTemplate plantilla = new TransactionTemplate(transacciones);
            plantilla.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            plantilla.executeWithoutResult(estado -> crear.run());
        } catch (RuntimeException e) {
            if (!yaExiste.getAsBoolean()) {   // si otra consulta lo copió a la vez, no es un fallo
                log.warn("No se pudo copiar el {} al módulo ({}); se reintentará en la próxima consulta.",
                        que, e.getClass().getSimpleName());
            }
        }
    }

    @Override
    public Optional<PacienteDTO> pacienteSinFicha(String pacienteId) {
        return buscar(pacienteId).map(OrigenFichaClinica::aDto);
    }

    @Override
    public Paciente crearFichaDePaciente(String pacienteId) {
        return guardar(buscar(pacienteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente", pacienteId)));
    }

    private Paciente guardar(ClinicaPaciente p) {
        return pacienteRepository.save(Paciente.builder()
                .id(String.valueOf(p.personaCod()))
                .nroHistoria(historia(p))
                .nombres(recortar(noVacio(p.nombreCompleto(), "Paciente " + p.personaCod()), 120))
                .iniciales(recortar(noVacio(p.iniciales(), "P"), 4))
                .fechaNac(p.fechaNac())
                .sexo(p.sexo())
                .apoderadoNombre(recortar(p.apoderadoNombre(), 120))
                .apoderadoTelefono(recortar(p.apoderadoTelefono(), 30))
                .cobertura(recortar(p.cobertura(), 120))
                .build());
    }

    @Override
    public Profesional crearProfesional(UsuarioAutenticado usuario) {
        Especialidad especialidad = especialidadRepository.findById(String.valueOf(usuario.getEspecialidadId()))
                .orElseThrow(() -> new RecursoNoEncontradoException("Especialidad", usuario.getEspecialidadId()));
        return profesionalRepository.save(Profesional.builder()
                .id(usuario.getProfesionalId())
                .nombres(recortar(noVacio(usuario.getNombreCompleto(), usuario.getNombreUsuario()), 120))
                .iniciales(recortar(noVacio(usuario.getIniciales(), "P"), 4))
                .especialidad(especialidad)
                .colegio(especialidad.getColegioProfesional())
                .build());
    }

    private Optional<ClinicaPaciente> buscar(String pacienteId) {
        try {
            return clinica.buscar(Integer.parseInt(pacienteId.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();   // los códigos de la clínica son numéricos
        }
    }

    private static PacienteDTO aDto(ClinicaPaciente p) {
        return new PacienteDTO(
                String.valueOf(p.personaCod()),
                historia(p),
                p.nombreCompleto(),
                p.iniciales(),
                p.fechaNac(),
                p.sexo(),
                List.of(),
                new ApoderadoDTO(p.apoderadoNombre(), null, p.apoderadoTelefono()),
                p.cobertura(),
                null);
    }

    /** nro_historia es único y obligatorio: sin historia clínica en la clínica se usa un valor derivado del código. */
    private static String historia(ClinicaPaciente p) {
        return p.historiaClinica() != null ? String.valueOf(p.historiaClinica()) : "S/HC-" + p.personaCod();
    }

    private static String noVacio(String valor, String alternativa) {
        return valor == null || valor.isBlank() ? alternativa : valor;
    }

    private static String recortar(String valor, int max) {
        return valor == null || valor.length() <= max ? valor : valor.substring(0, max);
    }
}
