package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.sanjuandedios.clinica.dto.CitaDTO;
import pe.sanjuandedios.clinica.dto.DiaAgendaDTO;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.service.Agenda;

@RestController
@RequestMapping("/api/v1/agenda")
@RequiredArgsConstructor
@Tag(name = "Agenda", description = "Citas del día y resumen mensual para la pantalla de agenda")
public class AgendaController {

    private final Agenda agendaService;

    @GetMapping
    @Operation(summary = "Pacientes citados en un día",
            description = "Citas del día ordenadas por hora. Sin 'fecha' devuelve las de hoy (zona horaria de Lima). "
                    + "Un terapeuta ve solo sus citas; neuropediatría y admin ven las de todo el centro.")
    public List<CitaDTO> citasDelDia(
            @Parameter(description = "Fecha ISO (yyyy-MM-dd). Por defecto, hoy.", example = "2026-12-03")
            @RequestParam(value = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return agendaService.citasDelDia(fecha, usuario);
    }

    @GetMapping("/resumen")
    @Operation(summary = "Citas por día de un mes",
            description = "Cantidad de citas de cada día del mes (solo días con citas), para marcar el calendario.")
    public List<DiaAgendaDTO> resumenDelMes(
            @Parameter(description = "Mes (yyyy-MM). Por defecto, el mes actual.", example = "2026-12")
            @RequestParam(value = "mes", required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return agendaService.resumenDelMes(mes, usuario);
    }

    @GetMapping("/paciente")
    @Operation(summary = "Días con sesión de un paciente",
            description = "Citas de los pacientes cuyo nombre (todas las palabras, en cualquier orden) o historia clínica "
                    + "coincide con el texto, desde 60 días atrás hasta 180 días adelante, por fecha.")
    public List<CitaDTO> buscarPorPaciente(
            @Parameter(description = "Nombre o historia clínica del paciente.", example = "Chirinos")
            @RequestParam("q") String texto,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return agendaService.buscarPorPaciente(texto, usuario);
    }
}
