package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;
import pe.sanjuandedios.clinica.config.TablasSoloModoLocal;

/**
 * Hay dos fuentes del esquema de las tablas {@code tea_*}: las migraciones de desarrollo ({@code db/migration}, con
 * datos ficticios) y el script de producción ({@code docs/tea_clinica_esquema.sql}). Esta prueba crea cada uno en una BD
 * distinta y compara columnas, restricciones, índices, disparadores, funciones y secuencias: si alguien cambia una
 * migración y olvida el script (o al revés), falla aquí.
 *
 * <p>Diferencias que se ignoran a propósito: la sintaxis de la columna autonumérica ({@code GENERATED ... AS IDENTITY}
 * en desarrollo, {@code BIGSERIAL} en producción por el PostgreSQL 9.1), el prefijo {@code tea_} de las funciones y el
 * historial de Flyway. Tampoco se comparan {@code tea_usuario} ni {@code tea_cita}, que solo existen en el modo local.
 */
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("El esquema de desarrollo (db/migration) coincide con el de producción (docs/tea_clinica_esquema.sql)")
class EsquemaDeDesarrolloCoincideConElDeProduccionTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final String[] CONSULTAS = {
            """
            SELECT '#COL ' || table_name || '.' || column_name || ' ' || data_type || ' ' || udt_name
                   || coalesce('(' || character_maximum_length || ')', '') || ' null=' || is_nullable || ' def='
                   || CASE WHEN is_identity = 'YES' OR column_default LIKE 'nextval(%' THEN 'AUTO'
                           ELSE coalesce(column_default, '-') END
            FROM information_schema.columns
            WHERE table_schema = 'tea_clinica' AND table_name NOT LIKE '%flyway%'""",
            """
            SELECT '#CON ' || c.conrelid::regclass::text || ' ' || c.contype::text || ' '
                   || regexp_replace(pg_get_constraintdef(c.oid), 'tea_fn_', 'fn_', 'g')
            FROM pg_constraint c JOIN pg_namespace n ON n.oid = c.connamespace
            WHERE n.nspname = 'tea_clinica' AND c.conrelid::regclass::text NOT LIKE '%flyway%'""",
            """
            SELECT '#IDX ' || regexp_replace(indexdef, 'INDEX [a-z_0-9]+ ON', 'INDEX X ON')
            FROM pg_indexes WHERE schemaname = 'tea_clinica' AND tablename NOT LIKE '%flyway%'""",
            """
            SELECT '#TRG ' || t.tgrelid::regclass || ' ' || t.tgname || ' '
                   || regexp_replace(pg_get_triggerdef(t.oid), 'tea_fn_', 'fn_', 'g')
            FROM pg_trigger t JOIN pg_class c ON c.oid = t.tgrelid JOIN pg_namespace n ON n.oid = c.relnamespace
            WHERE NOT t.tgisinternal AND n.nspname = 'tea_clinica' AND c.relname NOT LIKE '%flyway%'""",
            """
            SELECT '#FUN ' || regexp_replace(p.proname, '^tea_', '') || ' ' || regexp_replace(p.prosrc, '\\s+', ' ', 'g')
            FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace WHERE n.nspname = 'tea_clinica'""",
            """
            SELECT '#SEQ ' || sequencename || ' start=' || start_value
            FROM pg_sequences WHERE schemaname = 'tea_clinica' AND sequencename NOT LIKE '%\\_id\\_seq'"""};

    @Test
    void ambasFuentesCreanElMismoEsquema() throws Exception {
        try (Connection admin = conexion(POSTGRES.getDatabaseName()); Statement s = admin.createStatement()) {
            s.execute("CREATE DATABASE desarrollo");
            s.execute("CREATE DATABASE produccion");
        }
        // Desarrollo: las migraciones de Flyway.
        Flyway.configure()
                .dataSource(url("desarrollo"), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas("tea_clinica").defaultSchema("tea_clinica")
                .locations("classpath:db/migration")
                .load().migrate();
        // Producción: el esquema vacío que deja el DBA (permisos_bd.sql) y el script, con psql.
        try (Connection c = conexion("produccion"); Statement s = c.createStatement()) {
            s.execute("CREATE SCHEMA tea_clinica");
        }
        POSTGRES.copyFileToContainer(MountableFile.forHostPath(Path.of("docs/tea_clinica_esquema.sql").toAbsolutePath()),
                "/tmp/tea_clinica_esquema.sql");
        var psql = POSTGRES.execInContainer("psql", "-U", POSTGRES.getUsername(), "-d", "produccion",
                "-v", "ON_ERROR_STOP=1", "-f", "/tmp/tea_clinica_esquema.sql");
        assertThat(psql.getExitCode()).as("psql: %s", psql.getStderr()).isZero();

        // tea_usuario y tea_cita solo existen en desarrollo (modo local): con la clínica se usan tbl_usuario y la agenda real.
        List<String> desarrollo = esquema("desarrollo").stream()
                .filter(l -> TablasSoloModoLocal.TABLAS.stream().noneMatch(l::contains)).toList();
        List<String> produccion = esquema("produccion");

        assertThat(desarrollo).hasSizeGreaterThan(200);
        assertThat(soloEn(desarrollo, produccion)).as("solo en las migraciones de desarrollo").isEmpty();
        assertThat(soloEn(produccion, desarrollo)).as("solo en docs/tea_clinica_esquema.sql").isEmpty();
    }

    private static List<String> soloEn(List<String> a, List<String> b) {
        TreeSet<String> diferencia = new TreeSet<>(a);
        diferencia.removeAll(b);
        return new ArrayList<>(diferencia);
    }

    private static List<String> esquema(String bd) throws Exception {
        List<String> lineas = new ArrayList<>();
        try (Connection c = conexion(bd); Statement s = c.createStatement()) {
            for (String consulta : CONSULTAS) {
                try (ResultSet r = s.executeQuery(consulta)) {
                    while (r.next()) {
                        lineas.add(r.getString(1));
                    }
                }
            }
        }
        return lineas;
    }

    private static String url(String bd) {
        return "jdbc:postgresql://%s:%d/%s".formatted(POSTGRES.getHost(),
                POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT), bd);
    }

    private static Connection conexion(String bd) throws Exception {
        return DriverManager.getConnection(url(bd), POSTGRES.getUsername(), POSTGRES.getPassword());
    }
}
