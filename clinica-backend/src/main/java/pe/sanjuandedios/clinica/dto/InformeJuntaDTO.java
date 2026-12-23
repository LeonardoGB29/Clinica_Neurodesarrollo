package pe.sanjuandedios.clinica.dto;

import java.time.Instant;
import java.time.LocalDate;

/** Informe de junta de un paciente. {@code editable}: el usuario que consulta es su autor y puede corregirlo. */
public record InformeJuntaDTO(
        String id,
        LocalDate date,
        String report,
        String indications,
        String authorName,
        Instant updatedAt,
        boolean editable) {}
