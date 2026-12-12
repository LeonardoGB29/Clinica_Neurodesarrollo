package pe.sanjuandedios.clinica.config;

import javax.sql.DataSource;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.sanjuandedios.clinica.clinicadb.ClinicaDb;
import pe.sanjuandedios.clinica.security.Md5HexPasswordEncoder;

/** Lectura de las tablas de la clínica por la conexión única de la aplicación y verificación de sus contraseñas (solo con {@code app.clinica.enabled=true}). */
@Configuration
@ClinicaHabilitada
class ClinicaDbConfig {

    @Bean
    ClinicaDb clinicaDb(DataSource dataSource) {
        return new ClinicaDb(dataSource);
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
