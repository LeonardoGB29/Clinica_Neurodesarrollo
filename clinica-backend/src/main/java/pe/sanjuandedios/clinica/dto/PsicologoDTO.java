package pe.sanjuandedios.clinica.dto;

/**
 * Psicólogo del centro y la especialidad que tiene asignada en el módulo.
 *
 * @param specialtyId {@code CO} (Terapia Conductual), {@code AP} (Terapia de Aprendizaje) o {@code null} si aún no la tiene
 */
public record PsicologoDTO(String id, String fullName, String account, String specialtyId) {}
