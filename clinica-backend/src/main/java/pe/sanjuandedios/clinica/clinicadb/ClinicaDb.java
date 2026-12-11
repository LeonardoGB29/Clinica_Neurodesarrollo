package pe.sanjuandedios.clinica.clinicadb;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

/**
 * Acceso JDBC a la BD de la clínica (PostgreSQL 9.1, esquema {@code sch_clinica}), siempre de SOLO LECTURA.
 * Es un envoltorio y NO un bean {@code DataSource}, para no interferir con la base propia del módulo (Flyway/JPA).
 *
 * <p>Protecciones, porque la cuenta de la clínica tiene permisos de escritura en el servidor:
 * <ul>
 *   <li>{@code default_transaction_read_only=on} al iniciar la sesión (el servidor rechaza INSERT/UPDATE/DELETE);</li>
 *   <li>{@code readOnlyMode=always} y {@code setReadOnly(true)} en el driver, también en autocommit;</li>
 *   <li>{@code statement_timeout} para que una consulta lenta no deje la API colgada.</li>
 * </ul>
 * El pool no exige que la BD esté accesible al crearse: si la VPN está caída, el error aparece al consultar (503).
 */
public final class ClinicaDb implements AutoCloseable {

    private final HikariDataSource dataSource;
    private final NamedParameterJdbcTemplate jdbc;

    private ClinicaDb(HikariDataSource dataSource) {
        this.dataSource = dataSource;
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /** Crea el pool de solo lectura; falla de inmediato si falta algún dato de conexión. */
    public static ClinicaDb conectar(ClinicaProperties.Datasource ds) {
        List<String> faltan = new ArrayList<>();
        if (vacio(ds.host())) faltan.add("CLINICA_DB_HOST");
        if (vacio(ds.name())) faltan.add("CLINICA_DB_NAME");
        if (vacio(ds.username())) faltan.add("CLINICA_DB_USER");
        if (vacio(ds.password())) faltan.add("CLINICA_DB_PASSWORD");
        if (!faltan.isEmpty()) {
            throw new IllegalStateException("Falta la conexión a la BD de la clínica: " + String.join(", ", faltan)
                    + ". Defínalas como variables de entorno o en clinica-backend/.env (ignorado por git).");
        }

        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName("clinica-solo-lectura");
        cfg.setJdbcUrl("jdbc:postgresql://%s:%d/%s".formatted(ds.host(), ds.port(), ds.name()));
        cfg.setUsername(ds.username());
        cfg.setPassword(ds.password());
        cfg.setReadOnly(true);
        cfg.setAutoCommit(true);
        cfg.setMaximumPoolSize(ds.maxConexiones());
        cfg.setMinimumIdle(0);
        cfg.setConnectionTimeout(5_000);
        cfg.setInitializationFailTimeout(-1);
        cfg.addDataSourceProperty("readOnlyMode", "always");
        cfg.addDataSourceProperty("options", "-c default_transaction_read_only=on -c statement_timeout=15000");
        cfg.addDataSourceProperty("ApplicationName", "clinica-api-solo-lectura");
        cfg.addDataSourceProperty("connectTimeout", "5");
        cfg.addDataSourceProperty("socketTimeout", "30");
        return new ClinicaDb(new HikariDataSource(cfg));
    }

    public NamedParameterJdbcTemplate jdbc() {
        return jdbc;
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
