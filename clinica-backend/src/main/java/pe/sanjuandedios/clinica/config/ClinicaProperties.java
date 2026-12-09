package pe.sanjuandedios.clinica.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Fuente de datos de la clínica ({@code app.clinica.*}): usuarios para el login y agenda de sesiones,
 * leídos en SOLO LECTURA del esquema {@code sch_clinica}.
 *
 * @param enabled              {@code true} usa la BD de la clínica; {@code false} usa las tablas locales (modo anterior)
 * @param datasource           conexión a la BD de la clínica
 * @param especialidades       códigos de especialidad ({@code espprofatencion_cod}) que pueden iniciar sesión
 *                             y cuyas sesiones se muestran en la agenda
 * @param exigirActivo         si es {@code true}, el login exige {@code usuario_estado = 1} y
 *                             {@code profatencion_espmedica_habilitado = 1} (su significado aún no está confirmado)
 * @param cacheUsuarioSegundos segundos que se reutiliza un usuario ya cargado (el filtro JWT lo consulta en cada petición)
 */
@ConfigurationProperties(prefix = "app.clinica")
public record ClinicaProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue Datasource datasource,
        @DefaultValue({"96", "116", "119", "122"}) List<Integer> especialidades,
        @DefaultValue("false") boolean exigirActivo,
        @DefaultValue("30") int cacheUsuarioSegundos) {

    /** Conexión JDBC a la BD de la clínica. La contraseña solo se lee de variables de entorno / {@code .env}. */
    public record Datasource(
            String host,
            @DefaultValue("5433") int port,
            String name,
            String username,
            String password,
            @DefaultValue("5") int maxConexiones) {}
}
