package pe.sanjuandedios.clinica.clinicadb;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Datos del paciente tal como los guarda la clínica. Solo se copia lo que la ficha muestra: no se trae documento de
 * identidad, dirección, correo ni antecedentes clínicos.
 *
 * @param personaCod        {@code persona_cod}; es el id del paciente en toda la API
 * @param historiaClinica   {@code paciente_hstclinica_cod}; puede faltar
 * @param fechaNac          puede faltar en la clínica
 * @param sexo              "M", "F" o {@code null} si el código de la clínica no es reconocible
 * @param apoderadoNombre   apoderado ({@code paciente_apoderado} → persona); {@code null} si no tiene
 * @param apoderadoTelefono celular o, si no hay, teléfono fijo del apoderado
 * @param cobertura         negociación de precio de la receta del tratamiento más reciente
 */
public record ClinicaPaciente(
        int personaCod,
        String nombreCompleto,
        String iniciales,
        Integer historiaClinica,
        LocalDate fechaNac,
        String sexo,
        String apoderadoNombre,
        String apoderadoTelefono,
        String cobertura) {

    /** "M"/"F" (o MASCULINO/FEMENINO, en cualquier caja); cualquier otro valor, vacío o nulo → {@code null}. */
    static String sexoDe(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        return switch (codigo.trim().toUpperCase(Locale.ROOT).charAt(0)) {
            case 'M' -> "M";
            case 'F' -> "F";
            default -> null;
        };
    }
}
