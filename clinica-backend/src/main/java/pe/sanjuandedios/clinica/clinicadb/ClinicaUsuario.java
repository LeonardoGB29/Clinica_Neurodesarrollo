package pe.sanjuandedios.clinica.clinicadb;

/**
 * Usuario de la clínica con su especialidad (primera consulta del documento fuente).
 *
 * @param claveMd5 hash MD5 hexadecimal guardado por la clínica; solo vive en memoria y nunca se devuelve al cliente
 */
public record ClinicaUsuario(
        int personaCod,
        String cuenta,
        String claveMd5,
        String nombreCompleto,
        String iniciales,
        int especialidadCod,
        String especialidadDsc) {

    @Override
    public String toString() {
        return "ClinicaUsuario[personaCod=" + personaCod + ", cuenta=" + cuenta + ", especialidadCod=" + especialidadCod + "]";
    }
}
