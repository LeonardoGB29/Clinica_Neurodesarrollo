package pe.sanjuandedios.clinica.clinicadb;

import java.util.Optional;

/**
 * Especialidades de la clínica ({@code tbl_espprofatencion.espprofatencion_cod}) y su id en la API
 * ({@code specialtyId} del frontend). OJO: 119 es Terapia de Lenguaje y 122 Terapia Ocupacional
 * (el comentario del documento fuente de las consultas los tiene intercambiados).
 */
public enum EspecialidadClinica {
    PSICOLOGIA(96, "PS"),
    TERAPIA_FISICA(116, "TF"),
    TERAPIA_LENGUAJE(119, "TL"),
    TERAPIA_OCUPACIONAL(122, "TO");

    private final int codigo;
    private final String idApi;

    EspecialidadClinica(int codigo, String idApi) {
        this.codigo = codigo;
        this.idApi = idApi;
    }

    public int codigo() {
        return codigo;
    }

    /** Id que usa el frontend ({@code PS}, {@code TF}, {@code TL}, {@code TO}). */
    public String idApi() {
        return idApi;
    }

    public static Optional<EspecialidadClinica> deCodigo(int codigo) {
        for (EspecialidadClinica e : values()) {
            if (e.codigo == codigo) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    /** Id de la API para un código; si no está catalogado, el propio código como texto. */
    public static String idApiDe(int codigo) {
        return deCodigo(codigo).map(EspecialidadClinica::idApi).orElse(String.valueOf(codigo));
    }
}
