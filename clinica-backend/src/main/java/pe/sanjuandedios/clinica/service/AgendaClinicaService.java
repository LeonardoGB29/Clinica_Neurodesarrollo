package pe.sanjuandedios.clinica.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.sanjuandedios.clinica.clinicadb.ClinicaAgendaRepository;
import pe.sanjuandedios.clinica.clinicadb.EspecialidadClinica;
import pe.sanjuandedios.clinica.clinicadb.SesionAgenda;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.domain.EstadoCita;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.dto.CitaDTO;
import pe.sanjuandedios.clinica.dto.CitaDTO.PacienteResumenDTO;
import pe.sanjuandedios.clinica.dto.DiaAgendaDTO;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * Agenda desde la BD de la clínica (solo lectura): las sesiones programadas
 * ({@code tbl_tratamiento_sesion} y, para Psicología, {@code tbl_psicologia_serv_sesion}).
 * Un terapeuta ve solo sus sesiones; los superusuarios (neuropediatría y admin), las de todo el centro.
 */
@Service
@ClinicaHabilitada
@RequiredArgsConstructor
public class AgendaClinicaService implements Agenda {

    /** Minutos de una sesión cuando la clínica no la informa (la duración observada es de 30). */
    private static final int DURACION_POR_DEFECTO = 30;

    private final ClinicaAgendaRepository repositorio;
    private final OrigenFicha origenFicha;
    private final ProfesionalRepository profesionales;
    /** Reloj en la zona horaria de la clínica (ver ClockConfig). */
    private final Clock clock;

    @Override
    public List<CitaDTO> citasDelDia(LocalDate fecha, UsuarioAutenticado usuario) {
        if (!tieneAgenda(usuario)) {
            return List.of();
        }
        LocalDate dia = fecha != null ? fecha : LocalDate.now(clock);
        return registrarYConvertir(usuario, repositorio.sesionesDelDia(personaDe(usuario), dia));
    }

    @Override
    public List<CitaDTO> citasDeSemana(LocalDate fecha, UsuarioAutenticado usuario) {
        if (!tieneAgenda(usuario)) {
            return List.of();
        }
        LocalDate lunes = Agenda.lunesDe(fecha != null ? fecha : LocalDate.now(clock));
        return registrarYConvertir(usuario, repositorio.sesionesEntre(personaDe(usuario), lunes, lunes.plusDays(6)));
    }

    @Override
    public List<DiaAgendaDTO> resumenDeSemana(LocalDate fecha, UsuarioAutenticado usuario) {
        if (!tieneAgenda(usuario)) {
            return List.of();
        }
        LocalDate lunes = Agenda.lunesDe(fecha != null ? fecha : LocalDate.now(clock));
        return repositorio.contarPorDia(personaDe(usuario), lunes, lunes.plusDays(6)).stream()
                .map(d -> new DiaAgendaDTO(d.dia(), d.total()))
                .toList();
    }

    @Override
    public List<CitaDTO> buscarPorPaciente(String texto, LocalDate fecha, UsuarioAutenticado usuario) {
        if (!tieneAgenda(usuario) || texto == null || texto.isBlank()) {
            return List.of();
        }
        LocalDate lunes = Agenda.lunesDe(fecha != null ? fecha : LocalDate.now(clock));
        return registrarYConvertir(usuario,
                repositorio.buscarPorPaciente(personaDe(usuario), texto, lunes, lunes.plusDays(6)));
    }

    /** Los pacientes nuevos de esta agenda (y el profesional) se copian a las tablas tea_* del módulo. */
    private List<CitaDTO> registrarYConvertir(UsuarioAutenticado usuario, List<SesionAgenda> sesiones) {
        origenFicha.registrarAgenda(usuario, sesiones.stream().map(s -> String.valueOf(s.pacienteCod())).distinct().toList());
        return aCitas(sesiones);
    }

    /** Los terapeutas ven su agenda y los superusuarios la del centro; nadie más tiene agenda. */
    private static boolean tieneAgenda(UsuarioAutenticado usuario) {
        return usuario != null && (usuario.esSuperusuario() || personaDe(usuario) != null);
    }

    /** Código de persona del terapeuta (su {@code profesionalId}); {@code null} = todo el centro. */
    private static Integer personaDe(UsuarioAutenticado usuario) {
        if (usuario.esSuperusuario() || !usuario.tieneProfesional()) {
            return null;
        }
        try {
            return Integer.parseInt(usuario.getProfesionalId());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** La especialidad de una sesión de Psicología es la asignada a su psicólogo (Conductual o Aprendizaje). */
    private List<CitaDTO> aCitas(List<SesionAgenda> sesiones) {
        List<String> psicologos = sesiones.stream()
                .filter(s -> s.especialidadCod() == EspecialidadClinica.PSICOLOGIA.codigo())
                .map(s -> String.valueOf(s.profesionalCod()))
                .distinct()
                .toList();
        Map<String, String> asignadas = psicologos.isEmpty() ? Map.of()
                : profesionales.findAllById(psicologos).stream()
                        .collect(Collectors.toMap(Profesional::getId, p -> p.getEspecialidad().getId(), (a, b) -> a));
        return sesiones.stream().map(s -> aCita(s, asignadas)).toList();
    }

    private static CitaDTO aCita(SesionAgenda s, Map<String, String> especialidadDePsicologos) {
        return new CitaDTO(
                (long) s.sesionCod(),
                s.fechaProgramada().toLocalDate(),
                s.fechaProgramada().toLocalTime(),
                s.duracionMin() != null && s.duracionMin() > 0 ? s.duracionMin() : DURACION_POR_DEFECTO,
                estadoDe(s.asistencia()).toApi(),
                s.especialidadCod() == EspecialidadClinica.PSICOLOGIA.codigo()
                        ? especialidadDePsicologos.getOrDefault(String.valueOf(s.profesionalCod()), "PS")
                        : EspecialidadClinica.idApiDe(s.especialidadCod()),
                s.especialidadDsc(),
                s.profesionalNombre(),
                new PacienteResumenDTO(
                        String.valueOf(s.pacienteCod()),
                        s.pacienteNombre(),
                        s.pacienteIniciales(),
                        s.historiaClinica() == null ? null : String.valueOf(s.historiaClinica()),
                        List.of()),
                (long) s.tratamientoCod(),
                s.recetaCod() == null ? null : s.recetaCod().longValue(),
                s.ordenCod() == null ? null : s.ordenCod().longValue(),
                s.segusCod(),
                s.segusDescripcion(),
                s.negociacion());
    }

    /**
     * {@code tratamiento_sesion_asistencia}: 0 = pendiente, 1 = asistió, 2 = cancelada/reprogramada. La columna
     * {@code tratamiento_sesion_estado} no sirve: vale siempre 0. El valor 2 aún no está confirmado con la clínica.
     */
    static EstadoCita estadoDe(Integer asistencia) {
        if (asistencia == null) {
            return EstadoCita.PROGRAMADA;
        }
        return switch (asistencia) {
            case 1 -> EstadoCita.ATENDIDA;
            case 2 -> EstadoCita.CANCELADA;
            default -> EstadoCita.PROGRAMADA;
        };
    }
}
