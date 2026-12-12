package pe.sanjuandedios.clinica.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reloj de la aplicación en la zona horaria de la clínica: define cuál es "hoy" aunque el servidor corra en UTC.
 * Los servicios lo reciben por inyección, de modo que las pruebas pueden fijar la fecha.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONA_CLINICA = ZoneId.of("America/Lima");

    @Bean
    public Clock clock() {
        return Clock.system(ZONA_CLINICA);
    }
}
