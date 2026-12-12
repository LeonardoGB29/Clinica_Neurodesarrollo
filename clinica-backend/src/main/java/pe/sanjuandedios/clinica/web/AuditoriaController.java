package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.sanjuandedios.clinica.auditoria.AuditoriaService;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Version;

@RestController
@RequestMapping("/api/v1/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDINADOR', 'SISTEMAS')")
@Tag(name = "Auditoría", description = "Versiones de cada registro: usuario, IP, fecha de creación y de modificación (coordinación y sistemas)")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @GetMapping("/{entidad}/{id}")
    @Operation(summary = "Historial de versiones de un registro",
            description = "entidad: paciente, profesional, banco-objetivo, ciclo, objetivo, paso, sesion, "
                    + "evaluacion-objetivo, evaluacion-paso, resultado-gas o nota.")
    public List<Version> historial(@PathVariable String entidad, @PathVariable String id) {
        return auditoriaService.historial(entidad, id);
    }
}
