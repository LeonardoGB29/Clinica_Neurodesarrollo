package pe.sanjuandedios.clinica.domain;

/** Estado de una cita de la agenda. En la API se expone en minúsculas con guion (forma que espera el front). */
public enum EstadoCita {
    PROGRAMADA("scheduled"),
    EN_ATENCION("in-progress"),
    ATENDIDA("attended"),
    AUSENTE("absent"),
    CANCELADA("cancelled");

    private final String api;

    EstadoCita(String api) {
        this.api = api;
    }

    /** Valor usado en los DTOs. */
    public String toApi() {
        return api;
    }
}
