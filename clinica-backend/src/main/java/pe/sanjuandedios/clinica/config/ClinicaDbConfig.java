package pe.sanjuandedios.clinica.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.sanjuandedios.clinica.clinicadb.ClinicaDb;
import pe.sanjuandedios.clinica.security.Md5HexPasswordEncoder;

/** Conexión de solo lectura a la BD de la clínica y verificación de sus contraseñas (solo con {@code app.clinica.enabled=true}). */
@Configuration
@ClinicaHabilitada
class ClinicaDbConfig {

    @Bean(destroyMethod = "close")
    ClinicaDb clinicaDb(ClinicaProperties props) {
        return ClinicaDb.conectar(props.datasource());
    }

    /** Las contraseñas de la clínica son MD5 hexadecimal; solo se pueden verificar, nunca generar. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new Md5HexPasswordEncoder();
    }
}
