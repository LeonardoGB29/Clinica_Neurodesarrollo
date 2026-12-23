package pe.sanjuandedios.clinica.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.sanjuandedios.clinica.clinicadb.ClinicaDb;
import pe.sanjuandedios.clinica.security.Md5HexPasswordEncoder;

/**
 * Lectura de las tablas de la clínica y verificación de sus contraseñas (solo con {@code app.clinica.enabled=true}).
 * Se leen por la conexión única de la aplicación o, en modo híbrido, por una conexión aparte.
 */
@Configuration
@ClinicaHabilitada
class ClinicaDbConfig {

    @Bean
    ClinicaDb clinicaDb(DataSource dataSource, ConexionClinicaProperties conexion) {
        return new ClinicaDb(conexion.hibrida() ? poolDeLaClinica(conexion) : dataSource);
    }

    private static HikariDataSource poolDeLaClinica(ConexionClinicaProperties conexion) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("clinica-solo-lectura");
        config.setJdbcUrl(conexion.url());
        config.setUsername(conexion.username());
        config.setPassword(conexion.password());
        config.setReadOnly(true);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(10_000);
        config.setInitializationFailTimeout(-1);   // sin VPN la API arranca igual; responde 503 al consultar la clínica
        config.addDataSourceProperty("ApplicationName", "clinica-api");
        config.addDataSourceProperty("connectTimeout", "10");
        return new HikariDataSource(config);
    }

    /** Hibernate no exige tea_usuario ni tea_cita: en este modo no se crean (ver TablasSoloModoLocal). */
    @Bean
    HibernatePropertiesCustomizer sinTablasDelModoLocal() {
        return propiedades -> propiedades.put(AvailableSettings.HBM2DDL_FILTER_PROVIDER, new TablasSoloModoLocal());
    }

    /** Las contraseñas de la clínica son MD5 hexadecimal; solo se pueden verificar, nunca generar. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new Md5HexPasswordEncoder();
    }
}
