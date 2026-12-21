package pe.sanjuandedios.clinica.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Fuente de datos de la clínica ({@code app.clinica.*}): usuarios para el login y agenda de sesiones,
 * leídos en SOLO LECTURA del esquema {@code sch_clinica}. Se leen por la misma conexión que usa el módulo
 * ({@code spring.datasource.*}); aquí no hay datos de conexión.
 *
 * @param enabled              {@code true} usa la BD de la clínica; {@code false} usa las tablas locales (modo anterior)
 * @param especialidades       códigos de especialidad ({@code espprofatencion_cod}) de los terapeutas que pueden
 *                             iniciar sesión y cuyas sesiones se muestran en la agenda (96 Psicología, 119 T. Lenguaje,
 *                             122 T. Ocupacional)
 * @param cuentasAdmin         cuentas de la clínica con rol ADMIN (procesos y sistemas): ven todo, no modifican
 * @param exigirActivo         si es {@code true}, el login exige {@code usuario_estado = 1} y
 *                             {@code profatencion_espmedica_habilitado = 1} (su significado aún no está confirmado)
 * @param cacheUsuarioSegundos segundos que se reutiliza un usuario ya cargado (el filtro JWT lo consulta en cada petición)
 */
@ConfigurationProperties(prefix = "app.clinica")
public record ClinicaProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue({"96", "119", "122"}) List<Integer> especialidades,
        @DefaultValue({}) List<String> cuentasAdmin,
        @DefaultValue("false") boolean exigirActivo,
        @DefaultValue("30") int cacheUsuarioSegundos) {}
