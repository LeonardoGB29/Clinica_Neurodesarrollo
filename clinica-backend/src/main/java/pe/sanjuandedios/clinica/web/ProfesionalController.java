package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.sanjuandedios.clinica.dto.ProfesionalDTO;
import pe.sanjuandedios.clinica.dto.PsicologoDTO;
import pe.sanjuandedios.clinica.service.AsignacionEspecialidadService;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.service.ProfesionalService;

@RestController
@RequestMapping("/api/v1/profesionales")
@RequiredArgsConstructor
@Tag(name = "Profesionales")
public class ProfesionalController {

    private final ProfesionalService profesionalService;
    private final AsignacionEspecialidadService asignacion;

    @GetMapping("/me")
    @Operation(summary = "Profesional logueado", description = "Nombre, especialidad y colegiatura del profesional autenticado (cabecera de la ficha).")
    public ProfesionalDTO me(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return profesionalService.me(usuario);
    }

    @GetMapping("/psicologos")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Psicólogos y su especialidad",
            description = "Psicólogos del centro con la especialidad asignada: CO (Terapia Conductual), AP (Terapia de "
                    + "Aprendizaje) o null. Solo admin.")
    public List<PsicologoDTO> psicologos() {
        return asignacion.listar();
    }

    @PutMapping("/{id}/especialidad")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Asigna la especialidad de un psicólogo", description = "CO o AP. Solo admin.")
    public PsicologoDTO asignarEspecialidad(@PathVariable String id, @Valid @RequestBody AsignarEspecialidadRequest request) {
        return asignacion.asignar(id, request.specialtyId());
    }

    /** Especialidad a asignar: CO o AP. */
    public record AsignarEspecialidadRequest(@NotBlank String specialtyId) {}
}
