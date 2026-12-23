package pe.sanjuandedios.clinica.clinicadb;

import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * Acceso JDBC de SOLO LECTURA a las tablas de la clínica (esquema {@code sch_clinica}, PostgreSQL 9.1).
 *
 * <p>Normalmente usa el mismo {@link DataSource} que JPA (la BD de la clínica contiene también {@code tea_clinica}); en modo
 * híbrido recibe uno propio, porque las tablas del módulo están en otra BD. Para que desde aquí no se pueda modificar la clínica, cada consulta corre en una transacción de
 * solo lectura ({@link SoloLecturaDataSource}): el servidor rechaza INSERT, UPDATE y DELETE. Además, el DBA debe dar a la
 * cuenta de la API solo {@code SELECT} sobre {@code sch_clinica} (ver {@code docs/permisos_bd.sql}).
 *
 * <p>Es un envoltorio y NO un bean {@code DataSource}, para no interferir con JPA ni con Flyway.
 */
public final class ClinicaDb implements AutoCloseable {

    /** Tope por consulta: una consulta lenta no debe dejar la API colgada (503 si se supera). */
    private static final int SEGUNDOS_MAXIMOS_POR_CONSULTA = 15;

    private final NamedParameterJdbcTemplate jdbc;
    private final DataSource dataSource;

    public ClinicaDb(DataSource dataSource) {
        this.dataSource = dataSource;
        JdbcTemplate plantilla = new JdbcTemplate(new SoloLecturaDataSource(dataSource));
        plantilla.setQueryTimeout(SEGUNDOS_MAXIMOS_POR_CONSULTA);
        this.jdbc = new NamedParameterJdbcTemplate(plantilla);
    }

    public NamedParameterJdbcTemplate jdbc() {
        return jdbc;
    }

    /** Cierra el pool al apagar la aplicación (cerrar dos veces el pool compartido no tiene efecto). */
    @Override
    public void close() throws Exception {
        if (dataSource instanceof AutoCloseable pool) {
            pool.close();
        }
    }
}
