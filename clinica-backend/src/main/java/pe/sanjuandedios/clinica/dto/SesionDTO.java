package pe.sanjuandedios.clinica.dto;

import java.time.LocalDate;
import java.util.Map;

/**
 * Sesión registrada (solo lectura). Misma forma que los elementos de {@code sessionHistory} en mockData.js:
 * {@code evaluations[objectiveId] = { hits, total, text, retired }} (incluye objetivos retirados después). {@code id} y {@code professionalId} son adicionales.
 * {@code stepEvaluations[stepId] = { objectiveId, text, hits, total }}: subobjetivos evaluados, con el texto
 * que tenía el paso al guardar la sesión.
 */
public record SesionDTO(
        Long id,
        int number,
        LocalDate date,
        String professionalId,
        String professionalName,
        Map<String, EvaluacionDTO> evaluations,
        Map<String, EvaluacionPasoDTO> stepEvaluations,
        String activity,
        String achievement,
        String observations) {

    /**
     * Aciertos sobre intentos de un objetivo en la sesión, con el texto del objetivo: así el historial lo muestra
     * aunque después se haya retirado del ciclo ({@code retired}).
     */
    public record EvaluacionDTO(int hits, int total, String text, boolean retired) {}

    /** Aciertos sobre intentos de un subobjetivo (paso) en la sesión. */
    public record EvaluacionPasoDTO(String objectiveId, String text, int hits, int total) {}
}
