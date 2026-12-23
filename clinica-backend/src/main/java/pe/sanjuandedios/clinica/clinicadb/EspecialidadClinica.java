package pe.sanjuandedios.clinica.clinicadb;

import java.util.Optional;

/**
 * Especialidades de la clínica ({@code tbl_espprofatencion.espprofatencion_cod}) que usan el módulo y su id en la API.
 * Psicología no tiene un id fijo: cada psicólogo es de Terapia Conductual ({@code CO}) o de Terapia de Aprendizaje
 * ({@code AP}) según lo asigne el administrador (la clínica no guarda esa diferencia).
 * OJO: 119 es Terapia de Lenguaje y 122 Terapia Ocupacional.
 */
public enum EspecialidadClinica {
    PSICOLOGIA(96, null),
    TERAPIA_LENGUAJE(119, "TL"),
    TERAPIA_OCUPACIONAL(122, "TO");

    /** Ids de las especialidades en que se divide Psicología. */
    public static final String CONDUCTUAL = "CO";
    public static final String APRENDIZAJE = "AP";

    private final int codigo;
    private final String idApi;

    EspecialidadClinica(int codigo, String idApi) {
        this.codigo = codigo;
        this.idApi = idApi;
    }

    public int codigo() {
        return codigo;
    }

    /** Id que usa la API ({@code TL}, {@code TO}); {@code null} en Psicología (depende del profesional). */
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

    /** Id de la API para un código; Psicología como {@code PS} y lo no catalogado como el propio código. */
    public static String idApiDe(int codigo) {
        return deCodigo(codigo).map(e -> e.idApi != null ? e.idApi : "PS").orElse(String.valueOf(codigo));
    }

    /**
     * Neuropediatría en la clínica: "NEUROLOGIA PEDIATRICA". Se compara el código y no la descripción porque la 121 es
     * "TERAPIA FÍSICA EN NEUROPEDIATRÍA", que no debe ser superusuario.
     */
    public static final int NEUROPEDIATRIA = 72;
}
