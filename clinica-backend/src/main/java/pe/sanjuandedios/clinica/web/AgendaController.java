package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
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

    @GetMapping("/semana")
    @Operation(summary = "Citas de una semana",
            description = "Todas las citas de la semana (lunes a domingo) de la fecha, por fecha y hora, en una sola consulta. "
                    + "Es la que usa la pantalla de agenda.")
    public List<CitaDTO> citasDeSemana(
            @Parameter(description = "Cualquier día de la semana (yyyy-MM-dd). Por defecto, hoy.", example = "2026-12-03")
            @RequestParam(value = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return agendaService.citasDeSemana(fecha, usuario);
    }

    @GetMapping("/resumen")
    @Operation(summary = "Citas por día de una semana",
            description = "Cantidad de citas de cada día de la semana (lunes a domingo) de la fecha, solo días con citas, "
                    + "para marcar el calendario.")
    public List<DiaAgendaDTO> resumenDeSemana(
            @Parameter(description = "Cualquier día de la semana (yyyy-MM-dd). Por defecto, hoy.", example = "2026-12-03")
            @RequestParam(value = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return agendaService.resumenDeSemana(fecha, usuario);
    }

    @GetMapping("/paciente")
    @Operation(summary = "Días con sesión de un paciente",
            description = "Citas de los pacientes cuyo nombre (todas las palabras, en cualquier orden) o historia clínica "
                    + "coincide con el texto, en la semana (lunes a domingo) de la fecha, por fecha.")
    public List<CitaDTO> buscarPorPaciente(
            @Parameter(description = "Nombre o historia clínica del paciente.", example = "Chirinos")
            @RequestParam("q") String texto,
            @Parameter(description = "Cualquier día de la semana a consultar. Por defecto, hoy.", example = "2026-12-03")
            @RequestParam(value = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return agendaService.buscarPorPaciente(texto, fecha, usuario);
    }
}
