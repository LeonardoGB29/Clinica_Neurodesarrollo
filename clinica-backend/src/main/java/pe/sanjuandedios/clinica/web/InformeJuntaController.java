package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.sanjuandedios.clinica.dto.EvaluacionTerapiaDTO;
import pe.sanjuandedios.clinica.dto.InformeJuntaDTO;
import pe.sanjuandedios.clinica.dto.Requests.InformeJuntaRequest;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.service.EvaluacionJuntaService;
import pe.sanjuandedios.clinica.service.InformeJuntaService;

@RestController
@RequestMapping("/api/v1/pacientes/{id}/informes-junta")
@RequiredArgsConstructor
@Tag(name = "Informes de junta", description = "Los redacta neuropediatría y los lee todo el equipo del paciente")
public class InformeJuntaController {

    private final InformeJuntaService informeJuntaService;
    private final EvaluacionJuntaService evaluacionJuntaService;

    @GetMapping
    @Operation(summary = "Informes de junta del paciente", description = "Del más reciente al más antiguo.")
    public List<InformeJuntaDTO> listar(@PathVariable String id, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return informeJuntaService.listar(id, usuario);
    }

    @GetMapping("/evaluacion")
    @Operation(summary = "Evaluación del paciente en todas sus terapias a la fecha de una junta",
            description = "Último ciclo de cada especialidad con sus objetivos y sesiones hasta 'fecha' (hoy si se omite).")
    public List<EvaluacionTerapiaDTO> evaluacion(
            @PathVariable String id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return evaluacionJuntaService.obtener(id, fecha);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Publica el informe de una junta", description = "Solo neuropediatría (403 para los demás).")
    public InformeJuntaDTO crear(@PathVariable String id, @Valid @RequestBody InformeJuntaRequest request,
                                 @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return informeJuntaService.crear(id, request, usuario);
    }

    @PutMapping("/{informeId}")
    @Operation(summary = "Corrige un informe de junta", description = "Solo quien lo redactó (403 para los demás).")
    public InformeJuntaDTO corregir(@PathVariable String id, @PathVariable String informeId,
                                    @Valid @RequestBody InformeJuntaRequest request,
                                    @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return informeJuntaService.corregir(id, informeId, request, usuario);
    }
}
