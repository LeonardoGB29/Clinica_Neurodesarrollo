package pe.sanjuandedios.clinica;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Conecta la aplicación a un PostgreSQL de prueba igual que en producción: una sola conexión cuyo esquema es
 * {@code tea_clinica} (las tablas {@code sch_clinica} de la clínica se leen con el nombre completo).
 */
public final class BdDePrueba {

    /** Esquema de las tablas tea_* (el mismo valor por defecto de {@code DB_SCHEMA}). */
    public static final String ESQUEMA_DEL_MODULO = "tea_clinica";

    /** Migraciones de desarrollo: esquema completo con usuarios y pacientes ficticios. */
    public static final String MIGRACIONES_DE_DESARROLLO = "classpath:db/migration";

    private BdDePrueba() {}

    /**
     * Apunta {@code spring.datasource.*} al contenedor y activa Flyway con las migraciones indicadas. En producción
     * Flyway está apagado (el esquema se migra a mano); las pruebas con datos ficticios lo encienden aquí.
     */
    public static void conectar(DynamicPropertyRegistry registry, PostgreSQLContainer<?> contenedor, String migraciones) {
        registry.add("spring.datasource.url", () -> urlConEsquema(contenedor));
        registry.add("spring.datasource.username", contenedor::getUsername);
        registry.add("spring.datasource.password", contenedor::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.locations", () -> migraciones);
    }

    /** URL JDBC del contenedor con {@code currentSchema=tea_clinica}. */
    public static String urlConEsquema(PostgreSQLContainer<?> contenedor) {
        String url = contenedor.getJdbcUrl();
        return url + (url.contains("?") ? "&" : "?") + "currentSchema=" + ESQUEMA_DEL_MODULO;
    }
}
