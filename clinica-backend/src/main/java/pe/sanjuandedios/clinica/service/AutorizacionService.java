package pe.sanjuandedios.clinica.service;

import org.springframework.stereotype.Service;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.AccesoDenegadoException;

/**
 * Reglas de autorización por rol:
 * <ul>
 *   <li>TERAPEUTA: lee todo y modifica solo los registros de su especialidad.</li>
 *   <li>NEUROPEDIATRA y ADMIN: leen todo, no modifican la información clínica.</li>
 * </ul>
 */
@Service
public class AutorizacionService {

    /** Verifica que el usuario pueda modificar registros clínicos de la especialidad indicada. */
    public void verificarPuedeEditarEspecialidad(String especialidadId, UsuarioAutenticado usuario) {
        if (usuario == null) {
            throw new AccesoDenegadoException("No hay un usuario autenticado.");
        }
        if (usuario.esSuperusuario()) {
            throw new AccesoDenegadoException("Su rol solo permite ver la información clínica, no modificarla.");
        }
        if (usuario.getEspecialidadId() == null || !usuario.getEspecialidadId().equalsIgnoreCase(especialidadId)) {
            throw new AccesoDenegadoException(
                    "Solo los profesionales de la especialidad %s pueden modificar este registro.".formatted(especialidadId));
        }
    }
}
