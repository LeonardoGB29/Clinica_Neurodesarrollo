package pe.sanjuandedios.clinica.service;

/** Normalización de los textos que escribe el profesional (objetivos, pasos). */
final class Textos {

    private Textos() {}

    /** Quita los espacios de los extremos y colapsa los internos en uno solo; {@code null} → "". */
    static String normalizarEspacios(String texto) {
        return texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
    }
}
