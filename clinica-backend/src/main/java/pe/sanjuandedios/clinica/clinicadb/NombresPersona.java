package pe.sanjuandedios.clinica.clinicadb;

import java.util.Locale;

/**
 * Arma nombres desde {@code tbl_persona} sin la trampa del {@code ||} de SQL (un NULL vuelve nulo todo el nombre):
 * "APELLIDO PATERNO APELLIDO MATERNO, NOMBRE", igual que en las consultas de la clínica.
 */
final class NombresPersona {

    private NombresPersona() {}

    static String completo(String apellidoPaterno, String apellidoMaterno, String nombre) {
        String apellidos = (limpio(apellidoPaterno) + " " + limpio(apellidoMaterno)).trim();
        String nombres = limpio(nombre);
        if (apellidos.isEmpty()) {
            return nombres;
        }
        return nombres.isEmpty() ? apellidos : apellidos + ", " + nombres;
    }

    /** Nombre del paciente o, si la clínica no tiene ninguno, "Paciente 123 (sin nombre)" para poder reconocerlo. */
    static String dePaciente(int personaCod, String apellidoPaterno, String apellidoMaterno, String nombre) {
        String completo = completo(apellidoPaterno, apellidoMaterno, nombre);
        return completo.isEmpty() ? "Paciente " + personaCod + " (sin nombre)" : completo;
    }

    /** Inicial del nombre + inicial del apellido paterno, en mayúsculas (ej. "DANIELA" / "HUERTA" → "DH"). */
    static String iniciales(String apellidoPaterno, String nombre) {
        return (primeraLetra(nombre) + primeraLetra(apellidoPaterno)).toUpperCase(Locale.ROOT);
    }

    private static String primeraLetra(String texto) {
        String t = limpio(texto);
        return t.isEmpty() ? "" : t.substring(0, 1);
    }

    private static String limpio(String texto) {
        return texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
    }
}
