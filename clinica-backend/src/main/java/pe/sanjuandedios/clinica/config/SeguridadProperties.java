package pe.sanjuandedios.clinica.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parámetros de seguridad ({@code app.security.*}).
 *
 * @param jwt   clave y vigencia de los tokens
 * @param login límite de intentos fallidos de inicio de sesión
 */
@ConfigurationProperties(prefix = "app.security")
public record SeguridadProperties(Jwt jwt, Login login) {

    /**
     * @param secret                      clave HMAC de al menos 32 bytes; obligatoria
     * @param expirationMinutes           vigencia del token en minutos
     * @param permitirSecretoDeDesarrollo acepta las claves publicadas en el repositorio (solo para desarrollo)
     */
    public record Jwt(String secret, long expirationMinutes, boolean permitirSecretoDeDesarrollo) {}

    /**
     * @param maxIntentosUsuario fallos permitidos para un mismo usuario desde una misma IP dentro de la ventana
     * @param maxIntentosIp      fallos permitidos desde una misma IP (cualquier usuario) dentro de la ventana
     * @param ventanaMinutos     duración de la ventana y del bloqueo
     */
    public record Login(int maxIntentosUsuario, int maxIntentosIp, int ventanaMinutos) {}
}
