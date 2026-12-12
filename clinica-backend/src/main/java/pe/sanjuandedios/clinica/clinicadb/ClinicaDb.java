package pe.sanjuandedios.clinica.clinicadb;

import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * Acceso JDBC de SOLO LECTURA a las tablas de la clínica (esquema {@code sch_clinica}, PostgreSQL 9.1).
 *
 * <p>La aplicación tiene una única conexión a la BD: el mismo {@link DataSource} que usa JPA para las tablas del módulo
 * ({@code tea_clinica}). Para que desde aquí no se pueda modificar la clínica, cada consulta corre en una transacción de
 * solo lectura ({@link SoloLecturaDataSource}): el servidor rechaza INSERT, UPDATE y DELETE. Además, el DBA debe dar a la
 * cuenta de la API solo {@code SELECT} sobre {@code sch_clinica} (ver {@code docs/permisos_bd.sql}).
 *
 * <p>Es un envoltorio y NO un bean {@code DataSource}, para no interferir con JPA ni con Flyway.
 */
public final class ClinicaDb {

    /** Tope por consulta: una consulta lenta no debe dejar la API colgada (503 si se supera). */
    private static final int SEGUNDOS_MAXIMOS_POR_CONSULTA = 15;

    private final NamedParameterJdbcTemplate jdbc;

    public ClinicaDb(DataSource dataSource) {
        JdbcTemplate plantilla = new JdbcTemplate(new SoloLecturaDataSource(dataSource));
        plantilla.setQueryTimeout(SEGUNDOS_MAXIMOS_POR_CONSULTA);
        this.jdbc = new NamedParameterJdbcTemplate(plantilla);
    }

    public NamedParameterJdbcTemplate jdbc() {
        return jdbc;
    }
}
