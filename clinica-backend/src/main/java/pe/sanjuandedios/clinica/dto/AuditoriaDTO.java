package pe.sanjuandedios.clinica.dto;

import java.time.Instant;

/** Respuestas de {@code /api/v1/auditoria}. */
public final class AuditoriaDTO {

    private AuditoriaDTO() {}

    /**
     * Versión N de un registro: {@code username} e {@code ip} de quien hizo ese cambio (vacíos si lo hizo un proceso
     * interno sin usuario autenticado), {@code createdAt} la fecha de creación del registro y {@code modifiedAt} la
     * fecha de este cambio (igual a {@code createdAt} en la versión 1).
     */
    public record Version(int version, String username, String ip, Instant createdAt, Instant modifiedAt) {}
}
