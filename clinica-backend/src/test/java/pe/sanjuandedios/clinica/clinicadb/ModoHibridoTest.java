package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;
import pe.sanjuandedios.clinica.BdDePrueba;

/**
 * Modo híbrido con dos servidores: la clínica (PostgreSQL 9.1, solo {@code sch_clinica}) y una BD local con las tablas
 * {@code tea_*}, creada con los mismos archivos que monta docker-compose. La clínica no debe recibir nada.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.clinica.enabled=true")
@Testcontainers(disabledWithoutDocker = true)
class ModoHibridoTest {

    @Container
    static final PostgreSQLContainer<?> CLINICA = new PostgreSQLContainer<>("postgres:9.1")
            .withInitScripts("clinica/sch_clinica_esquema.sql", "clinica/sch_clinica_datos.sql");

    @Container
    static final PostgreSQLContainer<?> LOCAL = new PostgreSQLContainer<>("postgres:16-alpine")
            .withCopyFileToContainer(MountableFile.forHostPath("docker/tea-local/01-esquema.sql"), "/docker-entrypoint-initdb.d/01-esquema.sql")
            .withCopyFileToContainer(MountableFile.forHostPath("docs/tea_clinica_esquema.sql"), "/docker-entrypoint-initdb.d/02-tablas.sql");

    @DynamicPropertySource
    static void conexiones(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> BdDePrueba.urlConEsquema(LOCAL));
        registry.add("spring.datasource.username", LOCAL::getUsername);
        registry.add("spring.datasource.password", LOCAL::getPassword);
        registry.add("app.clinica.conexion.tea-host", LOCAL::getHost);
        registry.add("app.clinica.conexion.url", CLINICA::getJdbcUrl);
        registry.add("app.clinica.conexion.username", CLINICA::getUsername);
        registry.add("app.clinica.conexion.password", CLINICA::getPassword);
    }

    @Autowired
    TestRestTemplate rest;
    @Autowired
    JdbcTemplate local;
    @Autowired
    ClinicaDb clinicaDb;

    @Test
    void leeDeLaClinicaYGuardaSoloEnLaBdLocal() {
        ResponseEntity<JsonNode> login = rest.postForEntity("/api/v1/auth/login",
                Map.of("usuario", "fespinoza", "clave", "clinic2026"), JsonNode.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(login.getBody().get("token").asText());

        JsonNode agenda = rest.exchange("/api/v1/agenda?fecha=2026-12-03", HttpMethod.GET,
                new HttpEntity<>(cabeceras), JsonNode.class).getBody();
        assertThat(agenda).hasSize(3);

        ResponseEntity<JsonNode> ciclo = rest.exchange("/api/v1/pacientes/910006/ciclos", HttpMethod.POST,
                new HttpEntity<>(Map.of("specialtyId", "TO"), cabeceras), JsonNode.class);
        assertThat(ciclo.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        assertThat(local.queryForObject("SELECT creado_usuario FROM tea_ciclo WHERE paciente_id = '910006'", String.class))
                .isEqualTo("fespinoza");
        List<String> esquemasDeLaClinica = clinicaDb.jdbc().getJdbcOperations().queryForList(
                "SELECT DISTINCT table_schema::text FROM information_schema.tables "
                        + "WHERE table_schema NOT IN ('pg_catalog', 'information_schema')", String.class);
        assertThat(esquemasDeLaClinica).containsExactly("sch_clinica");
    }

    @Test
    void laConexionDeLaClinicaRechazaEscrituras() {
        assertThatThrownBy(() -> clinicaDb.jdbc().getJdbcOperations().update("UPDATE sch_clinica.tbl_usuario SET usuario_pass = 'x'"))
                .rootCause().hasMessageContaining("read-only transaction");
    }
}
