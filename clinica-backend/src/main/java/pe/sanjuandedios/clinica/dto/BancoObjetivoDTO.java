package pe.sanjuandedios.clinica.dto;

import java.util.List;

/**
 * Elemento del banco de objetivos. Misma forma que {@code objectiveBank[TO][i]} en mockData.js más
 * {@code specialtyId} y {@code steps} (pasos sugeridos que se copian al activar el objetivo).
 */
public record BancoObjetivoDTO(String id, String specialtyId, String text, List<String> steps) {}
