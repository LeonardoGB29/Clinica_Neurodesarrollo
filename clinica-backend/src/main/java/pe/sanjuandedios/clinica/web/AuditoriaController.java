package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.sanjuandedios.clinica.auditoria.AuditoriaService;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Revision;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Version;

@RestController
@RequestMapping("/api/v1/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDINADOR', 'SISTEMAS')")
@Tag(name = "Auditoría", description = "Versiones de cada registro: quién, cuándo, desde qué IP y qué cambió (coordinación y sistemas)")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @GetMapping("/revisiones")
    @Operation(summary = "Cambios confirmados en un período",
            description = "Por defecto los últimos 7 días; máximo 200, del más reciente al más antiguo.")
    public List<Revision> revisiones(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Nombre de usuario (opcional)") @RequestParam(required = false) String usuario) {
        return auditoriaService.revisiones(desde, hasta, usuario);
    }

    @GetMapping("/{entidad}/{id}")
    @Operation(summary = "Historial de versiones de un registro",
            description = "entidad: paciente, profesional, banco-objetivo, ciclo, objetivo, paso, sesion, "
                    + "evaluacion-objetivo, evaluacion-paso, resultado-gas o nota.")
    public List<Version> historial(@PathVariable String entidad, @PathVariable String id) {
        return auditoriaService.historial(entidad, id);
    }
}
