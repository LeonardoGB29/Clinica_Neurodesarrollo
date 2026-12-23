package pe.sanjuandedios.clinica.dto;

import java.util.List;

/**
 * Evaluación del paciente en una terapia a la fecha de una junta: el ciclo tal como estaba ese día (objetivos vigentes,
 * sesión en curso y estado) y sus sesiones registradas hasta entonces.
 */
public record EvaluacionTerapiaDTO(String specialtyId, String professionalName, CicloDTO cycle, List<SesionDTO> sessions) {}
