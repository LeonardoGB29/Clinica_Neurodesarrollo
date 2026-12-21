package pe.sanjuandedios.clinica.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.clinicadb.EspecialidadClinica;
import pe.sanjuandedios.clinica.domain.Especialidad;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.dto.PsicologoDTO;
import pe.sanjuandedios.clinica.repository.EspecialidadRepository;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;
import pe.sanjuandedios.clinica.security.ClinicaUserDetailsService;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;
import pe.sanjuandedios.clinica.web.error.ValidacionException;

/**
 * La clínica tiene una sola especialidad de Psicología; el centro la divide en Terapia Conductual y Terapia de
 * Aprendizaje. El administrador asigna una a cada psicólogo (se guarda en {@code tea_profesional}); sin ella el
 * psicólogo no puede entrar.
 */
@Service
@RequiredArgsConstructor
public class AsignacionEspecialidadService {

    private final Psicologos psicologos;
    private final ProfesionalRepository profesionales;
    private final EspecialidadRepository especialidades;
    private final ObjectProvider<ClinicaUserDetailsService> usuariosClinica;

    /** Psicólogos con la especialidad asignada (o {@code null}). */
    @Transactional(readOnly = true)
    public List<PsicologoDTO> listar() {
        List<PsicologoDTO> lista = psicologos.listar();
        Map<String, Profesional> asignados = profesionales.findAllById(lista.stream().map(PsicologoDTO::id).toList())
                .stream().collect(Collectors.toMap(Profesional::getId, Function.identity()));
        return lista.stream()
                .map(p -> new PsicologoDTO(p.id(), p.fullName(), p.account(),
                        Optional.ofNullable(asignados.get(p.id())).map(a -> a.getEspecialidad().getId()).orElse(null)))
                .toList();
    }

    /** Asigna Terapia Conductual ({@code CO}) o de Aprendizaje ({@code AP}) al psicólogo. */
    @Transactional
    public PsicologoDTO asignar(String psicologoId, String especialidadId) {
        if (!EspecialidadClinica.CONDUCTUAL.equals(especialidadId) && !EspecialidadClinica.APRENDIZAJE.equals(especialidadId)) {
            throw new ValidacionException("La especialidad debe ser CO (Terapia Conductual) o AP (Terapia de Aprendizaje).");
        }
        PsicologoDTO psicologo = psicologos.listar().stream()
                .filter(p -> p.id().equals(psicologoId))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("Psicólogo", psicologoId));
        Especialidad especialidad = especialidades.findById(especialidadId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Especialidad", especialidadId));
        Profesional profesional = profesionales.findById(psicologoId).orElseGet(() -> Profesional.builder()
                .id(psicologoId)
                .nombres(recortar(psicologo.fullName(), 120))
                .iniciales(iniciales(psicologo.fullName()))
                .build());
        profesional.setEspecialidad(especialidad);
        profesional.setColegio(especialidad.getColegioProfesional());
        profesionales.save(profesional);
        if (psicologo.account() != null) {
            usuariosClinica.ifAvailable(u -> u.olvidar(psicologo.account()));
        }
        return new PsicologoDTO(psicologo.id(), psicologo.fullName(), psicologo.account(), especialidadId);
    }

    private static String recortar(String texto, int max) {
        String t = texto == null || texto.isBlank() ? "Psicólogo" : texto.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private static String iniciales(String nombre) {
        StringBuilder sb = new StringBuilder();
        for (String parte : recortar(nombre, 120).replace(",", " ").split("\\s+")) {
            if (!parte.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(parte.charAt(0)));
            }
        }
        return sb.isEmpty() ? "P" : sb.toString();
    }
}
