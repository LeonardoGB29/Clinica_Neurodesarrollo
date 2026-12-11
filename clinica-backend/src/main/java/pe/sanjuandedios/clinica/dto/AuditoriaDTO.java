package pe.sanjuandedios.clinica.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Respuestas de {@code /api/v1/auditoria}. */
public final class AuditoriaDTO {

    private AuditoriaDTO() {}

    /** Quién hizo el cambio. Vacío si lo hizo un proceso interno sin usuario autenticado. */
    public record Autor(String userId, String username, String role, String professionalId) {}

    /** Desde dónde se hizo: IP del cliente, navegador y endpoint ({@code POST /api/v1/...}). */
    public record Origen(String ip, String userAgent, String method, String path) {}

    /** Revisión: un cambio confirmado, con las entidades que tocó. */
    public record Revision(long id, Instant date, Autor author, Origen origin, List<String> entities) {}

    /** Un campo que cambió de una versión a la siguiente. */
    public record Cambio(String field, Object before, Object after) {}

    /**
     * Versión N de un registro. {@code type}: CREADO, MODIFICADO o ELIMINADO. {@code changes}: diferencias con la
     * versión anterior (en la 1.ª, los valores iniciales). {@code data}: el registro completo en esa versión
     * (las relaciones se muestran por su id).
     */
    public record Version(int version, long revision, String type, Instant date, Autor author, Origen origin,
                          List<Cambio> changes, Map<String, Object> data) {}
}
