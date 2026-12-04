package pe.sanjuandedios.clinica.dto;

import java.time.LocalDate;

/** Cantidad de citas de un día (para marcar el calendario del mes). */
public record DiaAgendaDTO(LocalDate date, long total) {}
