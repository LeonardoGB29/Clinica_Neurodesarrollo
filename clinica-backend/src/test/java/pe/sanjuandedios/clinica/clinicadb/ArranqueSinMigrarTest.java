package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.sanjuandedios.clinica.BdDePrueba;
import pe.sanjuandedios.clinica.ClinicaBackendApplication;

/**
 * La aplicación NO crea tablas: contra una BD sin las tablas {@code tea_*} (como la de la clínica antes de que el DBA
 * ejecute {@code docs/tea_clinica_esquema.sql}) se niega a arrancar y no deja ni el esquema {@code tea_clinica} ni una sola tabla.
 */
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Sin las tablas tea_* la API no arranca y no crea nada")
class ArranqueSinMigrarTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:9.1");

    @Test
    void conLaBdSinLasTablasElArranqueFallaYNoSeCreaNingunaTabla() throws Exception {
        // Argumentos de línea de comandos: la precedencia más alta, por encima de application.yml y de clinica-backend/.env.
        var aplicacion = new SpringApplicationBuilder(ClinicaBackendApplication.class).web(WebApplicationType.NONE);

        assertThatThrownBy(() -> aplicacion.run(
                "--spring.datasource.url=" + BdDePrueba.urlConEsquema(POSTGRES),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword(),
                "--app.clinica.enabled=false"))
                .hasStackTraceContaining("Schema-validation: missing table");

        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var s = c.createStatement();
                ResultSet r = s.executeQuery("""
                        SELECT count(*) FROM information_schema.tables
                        WHERE table_schema NOT IN ('pg_catalog', 'information_schema')""")) {
            r.next();
            assertThat(r.getInt(1)).as("tablas creadas por la aplicación").isZero();
        }
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var s = c.createStatement();
                ResultSet r = s.executeQuery("SELECT count(*) FROM pg_namespace WHERE nspname = 'tea_clinica'")) {
            r.next();
            assertThat(r.getInt(1)).as("esquema tea_clinica creado por la aplicación").isZero();
        }
    }
}
