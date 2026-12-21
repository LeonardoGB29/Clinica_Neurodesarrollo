package pe.sanjuandedios.clinica.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.config.ClinicaDeshabilitada;
import pe.sanjuandedios.clinica.dto.CitaDTO;
import pe.sanjuandedios.clinica.dto.DiaAgendaDTO;
import pe.sanjuandedios.clinica.mapper.CitaMapper;
import pe.sanjuandedios.clinica.repository.CitaRepository;
import pe.sanjuandedios.clinica.repository.DiaAgendaProjection;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * Modo local: agenda de citas desde las tablas propias. Los profesionales ven solo sus citas; los superusuarios
 * (cuentas sin profesional asociado) ven las de todo el centro.
 */
@Service
@ClinicaDeshabilitada
@RequiredArgsConstructor
public class AgendaService implements Agenda {

    private final CitaRepository citaRepository;
    private final CitaMapper citaMapper;
    /** Reloj en la zona horaria de la clínica (ver ClockConfig). */
    private final Clock clock;

    /** Fecha de hoy en la zona horaria de la clínica. */
    public LocalDate hoy() {
        return LocalDate.now(clock);
    }

    /** Citas del día indicado (hoy si {@code fecha} es nulo), ordenadas por hora. */
    @Override
    @Transactional(readOnly = true)
    public List<CitaDTO> citasDelDia(LocalDate fecha, UsuarioAutenticado usuario) {
        LocalDate dia = fecha != null ? fecha : hoy();
        var citas = usuario.tieneProfesional()
                ? citaRepository.findByFechaAndProfesionalIdOrderByHoraAscIdAsc(dia, usuario.getProfesionalId())
                : citaRepository.findByFechaOrderByHoraAscIdAsc(dia);
        return citas.stream().map(citaMapper::toDto).toList();
    }

    /** Cantidad de citas por día del mes indicado (el actual si {@code mes} es nulo); solo días con citas. */
    @Override
    @Transactional(readOnly = true)
    public List<DiaAgendaDTO> resumenDelMes(YearMonth mes, UsuarioAutenticado usuario) {
        YearMonth objetivo = mes != null ? mes : YearMonth.from(hoy());
        LocalDate desde = objetivo.atDay(1);
        LocalDate hasta = objetivo.atEndOfMonth();
        List<DiaAgendaProjection> dias = usuario.tieneProfesional()
                ? citaRepository.contarPorDiaDeProfesional(desde, hasta, usuario.getProfesionalId())
                : citaRepository.contarPorDia(desde, hasta);
        return dias.stream().map(d -> new DiaAgendaDTO(d.getFecha(), d.getTotal())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CitaDTO> buscarPorPaciente(String texto, UsuarioAutenticado usuario) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        LocalDate hoy = hoy();
        return citaRepository.buscarPorPaciente(texto.trim(), hoy.minusDays(BUSQUEDA_DIAS_ATRAS),
                        hoy.plusDays(BUSQUEDA_DIAS_ADELANTE), usuario.tieneProfesional() ? usuario.getProfesionalId() : null)
                .stream().map(citaMapper::toDto).toList();
    }
}
