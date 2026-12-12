package pe.sanjuandedios.clinica.auditoria;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * Completa cada revisión con el usuario autenticado y la IP de la petición HTTP en curso.
 * Si el cambio no viene de una petición (p. ej. un proceso interno), esos campos quedan vacíos.
 *
 * <p>La IP es {@code request.getRemoteAddr()}. Con {@code server.forward-headers-strategy=native} Tomcat la resuelve
 * desde {@code X-Forwarded-For} cuando la petición llega desde una IP privada, por lo que es la del cliente real
 * detrás de Nginx, pero un equipo de la red interna puede falsearla enviando esa cabecera (ver {@code application.yml}).
 */
public class RevisionAuditoriaListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        RevisionAuditoria revision = (RevisionAuditoria) revisionEntity;
        usuarioActual().ifPresent(u -> revision.asignarUsuario(u.getNombreUsuario()));
        peticionActual().ifPresent(p -> revision.asignarIp(p.getRemoteAddr()));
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
