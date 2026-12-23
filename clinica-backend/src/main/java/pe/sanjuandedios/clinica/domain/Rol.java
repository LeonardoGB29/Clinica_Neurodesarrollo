package pe.sanjuandedios.clinica.domain;

/**
 * Roles del sistema.
 * <ul>
 *   <li>TERAPEUTA: llena la evolución de su especialidad (T. Ocupacional, T. Lenguaje, T. Conductual o T. Aprendizaje).</li>
 *   <li>NEUROPEDIATRA y ADMIN (procesos y sistemas): superusuarios; ven la evolución de todas las especialidades,
 *       pero no la modifican. Neuropediatría además redacta los informes de junta.</li>
 * </ul>
 */
public enum Rol {
    TERAPEUTA,
    NEUROPEDIATRA,
    ADMIN;

    /** Ve la evolución de todo el centro en solo lectura. */
    public boolean esSuperusuario() {
        return this == NEUROPEDIATRA || this == ADMIN;
    }
}
