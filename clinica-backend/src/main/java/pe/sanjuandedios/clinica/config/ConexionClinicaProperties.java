package pe.sanjuandedios.clinica.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Conexión a la BD de la clínica en modo híbrido ({@code app.clinica.conexion.*}): las tablas {@code tea_*} están en otra
 * BD ({@code TEA_DB_*}) y de esta solo se lee {@code sch_clinica}.
 *
 * @param teaHost servidor de las tablas {@code tea_*}; vacío = una sola BD para todo (la de {@code spring.datasource})
 */
@ConfigurationProperties(prefix = "app.clinica.conexion")
public record ConexionClinicaProperties(
        @DefaultValue("") String teaHost,
        @DefaultValue("") String url,
        @DefaultValue("") String username,
        @DefaultValue("") String password) {

    public boolean hibrida() {
        return !teaHost.isBlank();
    }

    /** Sin la contraseña, para que no llegue a un log. */
    @Override
    public String toString() {
        return "ConexionClinicaProperties[teaHost=%s, url=%s, username=%s]".formatted(teaHost, url, username);
    }
}
