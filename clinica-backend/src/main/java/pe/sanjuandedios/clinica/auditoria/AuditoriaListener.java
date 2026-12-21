package pe.sanjuandedios.clinica.auditoria;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * Completa la auditoría al crear y al modificar un registro: hora, usuario autenticado e IP de la petición.
 * Si el cambio no viene de una petición (p. ej. un proceso interno), usuario e IP quedan vacíos.
 *
 * <p>La IP es {@code request.getRemoteAddr()}. Tomcat la toma de {@code X-Forwarded-For} solo si la petición llega
 * desde un proxy de confianza ({@code server.tomcat.remoteip.internal-proxies}, variable {@code APP_PROXY_IPS}), y Nginx
 * reemplaza esa cabecera con la IP que ve, así que un cliente no puede falsearla.
 */
public class AuditoriaListener {

    @PrePersist
    void alCrear(Object entidad) {
        if (entidad instanceof Auditable a && a.getAuditoria() != null && a.getAuditoria().getCreadoEn() == null) {
            a.getAuditoria().registrarCreacion(Instant.now(), usuarioActual(), ipActual());
        }
    }

    @PreUpdate
    void alModificar(Object entidad) {
        if (entidad instanceof Auditable a && a.getAuditoria() != null) {
            a.getAuditoria().registrarModificacion(Instant.now(), usuarioActual(), ipActual());
        }
    }

    private static String usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario
                ? usuario.getNombreUsuario()
                : null;
    }

    private static String ipActual() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos
                ? atributos.getRequest().getRemoteAddr()
                : null;
    }
}
