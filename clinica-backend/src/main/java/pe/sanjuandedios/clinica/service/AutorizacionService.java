package pe.sanjuandedios.clinica.service;

import org.springframework.stereotype.Service;
import pe.sanjuandedios.clinica.domain.Rol;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.AccesoDenegadoException;

/**
 * Reglas de autorización por rol:
 * <ul>
 *   <li>TERAPEUTA: lee todo y modifica solo los registros de su especialidad.</li>
 *   <li>NEUROPEDIATRA: lee todo y redacta los informes de junta; no modifica la evolución de las terapias.</li>
 *   <li>ADMIN: lee todo, no modifica la información clínica.</li>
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

    /** Los informes de junta solo los redacta neuropediatría. */
    public void verificarPuedeRedactarInformeDeJunta(UsuarioAutenticado usuario) {
        if (usuario == null || usuario.getRol() != Rol.NEUROPEDIATRA) {
            throw new AccesoDenegadoException("Solo neuropediatría puede redactar el informe de la junta.");
        }
    }
}
