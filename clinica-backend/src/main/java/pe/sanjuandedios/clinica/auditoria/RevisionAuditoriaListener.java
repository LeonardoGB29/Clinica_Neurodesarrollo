package pe.sanjuandedios.clinica.auditoria;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.hibernate.envers.RevisionListener;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * Completa cada revisión con el usuario autenticado y los datos de la petición HTTP en curso.
 * Si el cambio no viene de una petición (p. ej. un proceso interno), esos campos quedan vacíos.
 *
 * <p>La IP es {@code request.getRemoteAddr()}: con {@code server.forward-headers-strategy=native} Tomcat ya la
 * resuelve desde {@code X-Forwarded-For} solo cuando la petición llega desde un proxy de red interna (Nginx del
 * frontend), así que un cliente externo no puede falsearla enviando esa cabecera.
 */
public class RevisionAuditoriaListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        RevisionAuditoria revision = (RevisionAuditoria) revisionEntity;
        usuarioActual().ifPresent(u -> revision.asignarAutor(
                u.getId(), u.getNombreUsuario(), u.getRol() != null ? u.getRol().name() : null, u.getProfesionalId()));
        peticionActual().ifPresent(p -> revision.asignarOrigen(
                p.getRemoteAddr(), p.getHeader(HttpHeaders.USER_AGENT), p.getMethod(), p.getRequestURI()));
    }

    private static Optional<UsuarioAutenticado> usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario
                ? Optional.of(usuario)
                : Optional.empty();
    }

    private static Optional<HttpServletRequest> peticionActual() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos
                ? Optional.of(atributos.getRequest())
                : Optional.empty();
    }
}
