package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;
import pe.sanjuandedios.clinica.BdDePrueba;
import pe.sanjuandedios.clinica.repository.ObjetivoCicloRepository;
import pe.sanjuandedios.clinica.service.PacienteService;

/**
 * Ensayo de la instalación en la BD existente de la clínica, paso por paso como lo hará el DBA: PostgreSQL 9.1 con el
 * esquema {@code sch_clinica} (tablas {@code tbl_*} y datos ficticios) ya creado; luego
 * <ol>
 *   <li>{@code docs/permisos_bd.sql}: cuenta {@code tea_app} (solo lectura en {@code sch_clinica}) y esquema {@code tea_clinica};</li>
 *   <li>{@code docs/tea_clinica_esquema.sql}, con {@code psql} y la cuenta {@code tea_app}: crea las tablas {@code tea_*};</li>
 *   <li>la API arranca con UNA conexión de esa cuenta, sin Flyway (la aplicación no crea tablas).</li>
 * </ol>
 * Como el contexto usa {@code ddl-auto: validate}, que arranque prueba también que Hibernate, Envers y la paginación
 * funcionan en un PostgreSQL 9.1 y que el script coincide con las entidades.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.clinica.enabled=true")
@Testcontainers(disabledWithoutDocker = true)
class InstalacionEnBdDeLaClinicaTest {

    private static final String ESQUEMA_CLINICA = "sch_clinica";
    private static final String ESQUEMA_MODULO = BdDePrueba.ESQUEMA_DEL_MODULO;
    private static final String CUENTA = "tea_app";
    private static final String CLAVE = "clave-de-prueba";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:9.1")
            .withInitScript("clinica/sch_clinica_esquema.sql");

    private static List<String> tablasDeLaClinicaAntes;
    private static int especialidadesMigradas;
    private static int filasDeDatosDePruebaMigradas;

    @Autowired
    TestRestTemplate rest;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    ObjetivoCicloRepository objetivoCicloRepository;
    @Autowired
    PacienteService pacienteService;

    @DynamicPropertySource
    static void conexion(DynamicPropertyRegistry registry) {
        // Una sola conexión: la cuenta de la API. Flyway queda apagado (valor de producción de application.yml).
        registry.add("spring.datasource.url", () -> BdDePrueba.urlConEsquema(POSTGRES));
        registry.add("spring.datasource.username", () -> CUENTA);
        registry.add("spring.datasource.password", () -> CLAVE);
    }

    @BeforeAll
    static void instalarComoLoHaraElDba() throws Exception {
        try (Connection admin = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            ScriptUtils.executeSqlScript(admin, new EncodedResource(new ClassPathResource("clinica/sch_clinica_datos.sql"), StandardCharsets.UTF_8));
            String permisos = Files.readString(Path.of("docs/permisos_bd.sql"), StandardCharsets.UTF_8)
                    .replace("nombre_de_la_bd", POSTGRES.getDatabaseName())
                    .replace("CAMBIAR_ESTA_CLAVE", CLAVE);
            ScriptUtils.executeSqlScript(admin, new EncodedResource(new ByteArrayResource(permisos.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
        }
        tablasDeLaClinicaAntes = tablas(ESQUEMA_CLINICA);

        // Las tablas del módulo, como las crea el DBA: psql (el cliente 9.1 del propio contenedor) con la cuenta tea_app.
        POSTGRES.copyFileToContainer(MountableFile.forHostPath(Path.of("docs/tea_clinica_esquema.sql").toAbsolutePath()),
                "/tmp/tea_clinica_esquema.sql");
        var psql = POSTGRES.execInContainer("psql", "-U", CUENTA, "-d", POSTGRES.getDatabaseName(),
                "-v", "ON_ERROR_STOP=1", "-f", "/tmp/tea_clinica_esquema.sql");
        assertThat(psql.getExitCode()).as("psql: %s", psql.getStderr()).isZero();

        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), CUENTA, CLAVE)) {
            especialidadesMigradas = contar(c, "tea_especialidad");
            for (String tabla : List.of("tea_profesional", "tea_paciente", "tea_ciclo",
                    "tea_sesion", "tea_banco_objetivo", "tea_nota_compartida", "tea_revision")) {
                filasDeDatosDePruebaMigradas += contar(c, tabla);
            }
        }
    }

    @Test
    void lasTablasDelModuloQuedanEnTeaClinicaYLasDeLaClinicaIntactas() throws SQLException {
        assertThat(tablas(ESQUEMA_CLINICA)).containsExactlyElementsOf(tablasDeLaClinicaAntes).allMatch(t -> t.startsWith("tbl_"));

        List<String> modulo = tablas(ESQUEMA_MODULO);
        assertThat(modulo).filteredOn(t -> t.startsWith("tea_")).hasSize(24)
                .contains("tea_paciente", "tea_ciclo", "tea_sesion", "tea_revision", "tea_ciclo_aud")
                .doesNotContain("tea_usuario", "tea_cita");
        assertThat(modulo).allMatch(t -> t.startsWith("tea_"));
        assertThat(tablas("public")).isEmpty();
    }

    @Test
    void elScriptSoloCargaElCatalogoDeEspecialidadesNoDatosDePrueba() {
        assertThat(especialidadesMigradas).isEqualTo(4);
        assertThat(filasDeDatosDePruebaMigradas).isZero();
    }

    @Test
    void lasUnicasTablasDeLaBdSonTbl_DeLaClinicaYTea_DelModulo() {
        // La regla de la aplicación: sch_clinica.tbl_* (que ya existen) y tea_clinica.tea_* (las de tea_clinica_esquema.sql).
        List<Map<String, Object>> tablas = jdbc.queryForList("""
                SELECT table_schema, table_name FROM information_schema.tables
                WHERE table_schema NOT IN ('pg_catalog', 'information_schema')""");

        assertThat(tablas).isNotEmpty().allSatisfy(t -> {
            String esquema = (String) t.get("table_schema");
            String tabla = (String) t.get("table_name");
            assertThat(esquema + "." + tabla).matches("sch_clinica\\.tbl_\\w+|tea_clinica\\.tea_\\w+");
        });
    }

    @Test
    void lasFuncionesYSecuenciasDelModuloLlevanElPrefijoTea() {
        List<String> funciones = jdbc.queryForList("""
                SELECT p.proname FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
                WHERE n.nspname = ? ORDER BY 1""", String.class, ESQUEMA_MODULO);
        assertThat(funciones).containsExactly("tea_fn_auditoria_inmutable", "tea_fn_registro_inmutable");

        // El search_path (currentSchema) resuelve las secuencias sin calificar el esquema.
        assertThat(jdbc.queryForObject("SELECT nextval('tea_banco_objetivo_seq')", Long.class)).isEqualTo(101L);
    }

    @Test
    void laPaginacionYLasConsultasDeExistenciaFuncionanEnPostgres91() {
        // Hibernate 6 generaría FETCH FIRST ? ROWS ONLY y el 9.1 respondería "syntax error at or near $n";
        // PostgreSQLLimitOffsetDialect lo reemplaza por LIMIT ? OFFSET ?.
        assertThat(objetivoCicloRepository.existsByCicloIdAndBancoObjetivoIdAndActivoTrue("ciclo", "objetivo")).isFalse();
        assertThat(pacienteService.buscar("mateo")).isEmpty();
    }

    @Test
    void laCuentaDeLaApiSoloLeeLaClinicaYLeeYEscribeElModulo() {
        // Leer sch_clinica sí; escribirlo no (permiso denegado por el servidor, no por la aplicación).
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sch_clinica.tbl_usuario", Integer.class)).isPositive();
        assertThatThrownBy(() -> jdbc.update("DELETE FROM sch_clinica.tbl_usuario")).hasStackTraceContaining("permission denied");
        assertThatThrownBy(() -> jdbc.update("UPDATE sch_clinica.tbl_persona SET persona_nmb1 = 'X'")).hasStackTraceContaining("permission denied");
        // El esquema del módulo sí se escribe.
        assertThat(jdbc.update("UPDATE tea_especialidad SET color = color")).isEqualTo(4);
        // Y la cuenta no puede crear nada dentro de la clínica.
        assertThatThrownBy(() -> jdbc.execute("CREATE TABLE sch_clinica.tea_intruso (id int)")).hasStackTraceContaining("permission denied");
    }

    @Test
    void loginAgendaYCopiaDePacientesFuncionanConLaCuentaDeLaApi() {
        ResponseEntity<JsonNode> login = rest.postForEntity("/api/v1/auth/login",
                Map.of("usuario", "fespinoza", "clave", "clinic2026"), JsonNode.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        Integer personasAntes = jdbc.queryForObject("SELECT count(*) FROM sch_clinica.tbl_persona", Integer.class);

        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(login.getBody().get("token").asText());
        ResponseEntity<JsonNode> agenda = rest.exchange("/api/v1/agenda?fecha=2026-12-03", HttpMethod.GET,
                new HttpEntity<>(cabeceras), JsonNode.class);

        assertThat(agenda.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(agenda.getBody()).isNotEmpty();
        // Lo que faltaba se copió al módulo (tea_clinica); la clínica no se tocó.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tea_paciente WHERE id IN ('910006', '910007')", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tea_profesional WHERE id = '900007'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sch_clinica.tbl_persona", Integer.class)).isEqualTo(personasAntes);
    }

    private static int contar(Connection c, String tabla) throws SQLException {
        try (var s = c.createStatement(); ResultSet r = s.executeQuery("SELECT count(*) FROM " + ESQUEMA_MODULO + "." + tabla)) {
            r.next();
            return r.getInt(1);
        }
    }

    private static List<String> tablas(String esquema) throws SQLException {
        try (Connection conexion = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var sentencia = conexion.prepareStatement(
                        "SELECT table_name FROM information_schema.tables WHERE table_schema = ? ORDER BY 1")) {
            sentencia.setString(1, esquema);
            try (ResultSet resultado = sentencia.executeQuery()) {
                List<String> nombres = new ArrayList<>();
                while (resultado.next()) {
                    nombres.add(resultado.getString(1));
                }
                return nombres;
            }
        }
    }
}
