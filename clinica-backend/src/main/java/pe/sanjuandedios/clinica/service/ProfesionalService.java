package pe.sanjuandedios.clinica.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.domain.Especialidad;
import pe.sanjuandedios.clinica.dto.ProfesionalDTO;
import pe.sanjuandedios.clinica.mapper.ProfesionalMapper;
import pe.sanjuandedios.clinica.repository.EspecialidadRepository;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;

@Service
@RequiredArgsConstructor
public class ProfesionalService {

    private final ProfesionalRepository profesionalRepository;
    private final EspecialidadRepository especialidadRepository;
    private final ProfesionalMapper profesionalMapper;

    /**
     * Datos del profesional logueado (cabecera de la ficha). Con la fuente de la clínica salen del propio usuario
     * autenticado (nombre y especialidad) y el colegio de su especialidad; el N.º de colegiatura y el correo no vienen
     * en esa consulta.
     */
    @Transactional(readOnly = true)
    public ProfesionalDTO me(UsuarioAutenticado usuario) {
        if (usuario.getNombreCompleto() != null) {
            String colegio = usuario.getEspecialidadId() == null ? null
                    : especialidadRepository.findById(usuario.getEspecialidadId())
                            .map(Especialidad::getColegioProfesional).orElse(null);
            return new ProfesionalDTO(usuario.getProfesionalId(), usuario.getNombreCompleto(), usuario.getIniciales(),
                    usuario.getEspecialidadId(), colegio, null, null);
        }
        if (!usuario.tieneProfesional()) {
            throw new RecursoNoEncontradoException(
                    "El usuario '%s' no tiene un profesional asociado.".formatted(usuario.getUsername()));
        }
        return profesionalRepository.findById(usuario.getProfesionalId())
                .map(profesionalMapper::toDto)
                .orElseThrow(() -> new RecursoNoEncontradoException("Profesional", usuario.getProfesionalId()));
    }
}
