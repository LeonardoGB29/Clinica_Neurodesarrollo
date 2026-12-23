package pe.sanjuandedios.clinica.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.domain.InformeJunta;
import pe.sanjuandedios.clinica.domain.Paciente;
import pe.sanjuandedios.clinica.domain.Rol;
import pe.sanjuandedios.clinica.dto.InformeJuntaDTO;
import pe.sanjuandedios.clinica.dto.Requests.InformeJuntaRequest;
import pe.sanjuandedios.clinica.repository.InformeJuntaRepository;
import pe.sanjuandedios.clinica.repository.PacienteRepository;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.AccesoDenegadoException;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;
import pe.sanjuandedios.clinica.web.error.ValidacionException;

/**
 * Informes de junta de un paciente: los redacta neuropediatría y los lee todo el equipo. Solo su autor puede corregirlos;
 * no se borran.
 */
@Service
@RequiredArgsConstructor
public class InformeJuntaService {

    private final InformeJuntaRepository informes;
    private final PacienteRepository pacientes;
    private final OrigenFicha origenFicha;
    private final AutorizacionService autorizacion;
    /** Reloj en la zona de la clínica (America/Lima). */
    private final Clock clock;

    /** Informes del paciente, del más reciente al más antiguo. */
    @Transactional(readOnly = true)
    public List<InformeJuntaDTO> listar(String pacienteId, UsuarioAutenticado usuario) {
        if (!pacientes.existsById(pacienteId)) {
            if (origenFicha.pacienteSinFicha(pacienteId).isPresent()) {
                return List.of();   // paciente de la clínica sin ficha: aún no hay informes
            }
            throw new RecursoNoEncontradoException("Paciente", pacienteId);
        }
        return informes.findByPacienteIdOrderByFechaDescAuditoriaCreadoEnDesc(pacienteId).stream()
                .map(i -> aDto(i, usuario))
                .toList();
    }

    /** Publica el informe. Si el paciente aún no tiene ficha en el módulo, se crea con los datos de la clínica. */
    @Transactional
    public InformeJuntaDTO crear(String pacienteId, InformeJuntaRequest request, UsuarioAutenticado usuario) {
        autorizacion.verificarPuedeRedactarInformeDeJunta(usuario);
        LocalDate fecha = fechaValida(request.date());
        Paciente paciente = pacientes.findById(pacienteId).orElseGet(() -> origenFicha.crearFichaDePaciente(pacienteId));
        InformeJunta informe = InformeJunta.builder()
                .id("junta-" + informes.siguienteSecuencia())
                .paciente(paciente)
                .fecha(fecha)
                .informe(request.report().trim())
                .indicaciones(vacioANulo(request.indications()))
                .autorNombre(nombreDe(usuario))
                .build();
        return aDto(informes.saveAndFlush(informe), usuario);
    }

    @Transactional
    public InformeJuntaDTO corregir(String pacienteId, String informeId, InformeJuntaRequest request,
                                    UsuarioAutenticado usuario) {
        autorizacion.verificarPuedeRedactarInformeDeJunta(usuario);
        InformeJunta informe = informes.findByIdAndPacienteId(informeId, pacienteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Informe de junta", informeId));
        if (!esAutor(informe, usuario)) {
            throw new AccesoDenegadoException("Solo quien redactó el informe puede corregirlo.");
        }
        informe.setFecha(request.date() == null ? informe.getFecha() : fechaValida(request.date()));
        informe.setInforme(request.report().trim());
        informe.setIndicaciones(vacioANulo(request.indications()));
        return aDto(informes.saveAndFlush(informe), usuario);
    }

    private LocalDate fechaValida(LocalDate fecha) {
        LocalDate hoy = LocalDate.now(clock);
        if (fecha != null && fecha.isAfter(hoy)) {
            throw new ValidacionException("La fecha de la junta no puede ser futura.");
        }
        return fecha != null ? fecha : hoy;
    }

    private static boolean esAutor(InformeJunta informe, UsuarioAutenticado usuario) {
        return usuario.getRol() == Rol.NEUROPEDIATRA
                && usuario.getNombreUsuario().equals(informe.getAuditoria().getCreadoUsuario());
    }

    private static String nombreDe(UsuarioAutenticado usuario) {
        String nombre = vacioANulo(usuario.getNombreCompleto());
        String autor = nombre != null ? nombre : usuario.getNombreUsuario();
        return autor.length() <= 120 ? autor : autor.substring(0, 120);
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static InformeJuntaDTO aDto(InformeJunta i, UsuarioAutenticado usuario) {
        return new InformeJuntaDTO(i.getId(), i.getFecha(), i.getInforme(), i.getIndicaciones(), i.getAutorNombre(),
                i.getAuditoria().getModificadoEn(), esAutor(i, usuario));
    }
}
