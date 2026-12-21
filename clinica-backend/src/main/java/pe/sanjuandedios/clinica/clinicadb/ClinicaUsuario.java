package pe.sanjuandedios.clinica.clinicadb;

import java.util.List;

/**
 * Cuenta de la clínica con todas sus especialidades (puede no tener ninguna).
 *
 * @param claveMd5 hash MD5 hexadecimal guardado por la clínica; solo vive en memoria y nunca se devuelve al cliente
 */
public record ClinicaUsuario(
        int personaCod,
        String cuenta,
        String claveMd5,
        String nombreCompleto,
        String iniciales,
        List<Especialidad> especialidades) {

    /** Especialidad de la clínica ({@code tbl_espprofatencion}). */
    public record Especialidad(int codigo, String descripcion) {}

    public boolean tieneEspecialidad(int codigo) {
        return especialidades.stream().anyMatch(e -> e.codigo() == codigo);
    }

    public boolean esNeuropediatra() {
        return especialidades.stream().anyMatch(e -> EspecialidadClinica.esNeuropediatria(e.descripcion()));
    }

    @Override
    public String toString() {
        return "ClinicaUsuario[personaCod=" + personaCod + ", cuenta=" + cuenta + ", especialidades=" + especialidades + "]";
    }
}
