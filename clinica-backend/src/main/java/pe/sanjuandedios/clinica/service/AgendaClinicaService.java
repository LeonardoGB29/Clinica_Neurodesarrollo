package pe.sanjuandedios.clinica.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.OptionalInt;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.sanjuandedios.clinica.clinicadb.ClinicaAgendaRepository;
import pe.sanjuandedios.clinica.clinicadb.EspecialidadClinica;
import pe.sanjuandedios.clinica.clinicadb.SesionAgenda;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.domain.EstadoCita;
import pe.sanjuandedios.clinica.dto.CitaDTO;
import pe.sanjuandedios.clinica.dto.CitaDTO.PacienteResumenDTO;
import pe.sanjuandedios.clinica.dto.DiaAgendaDTO;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * Agenda desde la BD de la clínica (solo lectura): las sesiones de tratamiento programadas del profesional
 * autenticado ({@code tbl_tratamiento_sesion}). Cada profesional ve únicamente sus sesiones; en este modo todos los
 * usuarios son profesionales (los que no lo sean no tienen agenda).
 */
@Service
@ClinicaHabilitada
@RequiredArgsConstructor
public class AgendaClinicaService implements Agenda {

    /** Minutos de una sesión cuando la clínica no la informa (la duración observada es de 30). */
    private static final int DURACION_POR_DEFECTO = 30;

    private final ClinicaAgendaRepository repositorio;
    private final OrigenFicha origenFicha;
    /** Reloj en la zona horaria de la clínica (ver ClockConfig). */
    private final Clock clock;

    @Override
    public List<CitaDTO> citasDelDia(LocalDate fecha, UsuarioAutenticado usuario) {
        OptionalInt profesional = personaDe(usuario);
        if (profesional.isEmpty()) {
            return List.of();
        }
        LocalDate dia = fecha != null ? fecha : LocalDate.now(clock);
        List<SesionAgenda> sesiones = repositorio.sesionesDelDia(profesional.getAsInt(), dia);
        // Los pacientes nuevos de esta agenda (y el profesional) se copian a las tablas tea_* del módulo.
        origenFicha.registrarAgenda(usuario, sesiones.stream().map(s -> String.valueOf(s.pacienteCod())).distinct().toList());
        return sesiones.stream().map(AgendaClinicaService::aCita).toList();
    }

    @Override
    public List<DiaAgendaDTO> resumenDelMes(YearMonth mes, UsuarioAutenticado usuario) {
        OptionalInt profesional = personaDe(usuario);
        if (profesional.isEmpty()) {
            return List.of();
        }
        YearMonth objetivo = mes != null ? mes : YearMonth.now(clock);
        return repositorio.contarPorDia(profesional.getAsInt(), objetivo.atDay(1), objetivo.atEndOfMonth()).stream()
                .map(d -> new DiaAgendaDTO(d.dia(), d.total()))
                .toList();
    }

    /** Código de persona del profesional (el {@code profesionalId} del usuario en este modo). */
    private static OptionalInt personaDe(UsuarioAutenticado usuario) {
        if (usuario == null || !usuario.tieneProfesional()) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(usuario.getProfesionalId()));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    private static CitaDTO aCita(SesionAgenda s) {
        return new CitaDTO(
                (long) s.sesionCod(),
                s.fechaProgramada().toLocalDate(),
                s.fechaProgramada().toLocalTime(),
                s.duracionMin() != null && s.duracionMin() > 0 ? s.duracionMin() : DURACION_POR_DEFECTO,
                estadoDe(s.asistencia()).toApi(),
                EspecialidadClinica.idApiDe(s.especialidadCod()),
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
