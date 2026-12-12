package pe.sanjuandedios.clinica.dto;

import java.time.OffsetDateTime;

/** Respuestas de {@code /api/v1/auditoria}. */
public final class AuditoriaDTO {

    private AuditoriaDTO() {}

    /**
     * Versión N de un registro: {@code username} e {@code ip} de quien hizo ese cambio (vacíos si lo hizo un proceso
     * interno sin usuario autenticado), {@code createdAt} la fecha de creación del registro y {@code modifiedAt} la
     * fecha de este cambio (igual a {@code createdAt} en la versión 1).
     * Las fechas van con la hora de Lima (UTC-05:00).
     */
    public record Version(
            int version, String username, String ip, OffsetDateTime createdAt, OffsetDateTime modifiedAt) {}
}
