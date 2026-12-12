package pe.sanjuandedios.clinica;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import pe.sanjuandedios.clinica.config.ClockConfig;

/**
 * Punto de entrada de la API REST del Sistema de Gestión Clínica Interdisciplinaria
 * (Centro de Neurodesarrollo TEA/TDAH – Clínica San Juan de Dios).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ClinicaBackendApplication {

    public static void main(String[] args) {
        fijarZonaHoraria();
        SpringApplication.run(ClinicaBackendApplication.class, args);
    }

    /**
     * La aplicación trabaja siempre en la hora de Lima, sin importar la zona del servidor (en Docker suele ser UTC).
     * Debe hacerse antes de arrancar Spring: la zona por defecto de la JVM la usan los registros (logs), el driver de
     * PostgreSQL (zona de la sesión: {@code now()}, {@code CURRENT_DATE}) y cualquier {@code LocalDate.now()} suelto.
     */
    static void fijarZonaHoraria() {
        TimeZone.setDefault(TimeZone.getTimeZone(ClockConfig.ZONA_CLINICA));
    }
}
