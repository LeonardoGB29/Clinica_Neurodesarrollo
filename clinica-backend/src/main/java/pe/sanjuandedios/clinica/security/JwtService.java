package pe.sanjuandedios.clinica.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pe.sanjuandedios.clinica.config.SeguridadProperties;

/** Emisión y validación de tokens JWT firmados con HS256 (jjwt). */
@Component
public class JwtService {

    private final SecretKey clave;
    private final Duration vigencia;

    /** Claves que están escritas en el repositorio (application.yml anterior, docker-compose, .env.example): son públicas. */
    static final Set<String> SECRETOS_PUBLICOS = Set.of(
            "clinica-san-juan-de-dios-neurodesarrollo-jwt-secreto-desarrollo-2026",
            "cambiar-este-secreto-en-produccion-por-uno-aleatorio-de-32-bytes",
            "cambiar-por-un-texto-aleatorio-de-al-menos-32-caracteres");

    @Autowired
    public JwtService(SeguridadProperties props) {
        this(props.jwt());
    }

    JwtService(SeguridadProperties.Jwt jwt) {
        this.clave = Keys.hmacShaKeyFor(validarSecreto(jwt).getBytes(StandardCharsets.UTF_8));
        this.vigencia = Duration.ofMinutes(jwt.expirationMinutes());
    }

    /** La API no arranca sin clave, con una clave corta ni con una de las claves públicas del repositorio. */
    private static String validarSecreto(SeguridadProperties.Jwt jwt) {
        String secreto = jwt.secret();
        if (secreto == null || secreto.isBlank()) {
            throw new IllegalStateException(
                    "Falta APP_JWT_SECRET (app.security.jwt.secret). Ver docs/CONFIGURAR_JWT.md.");
        }
        if (secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.security.jwt.secret debe tener al menos 32 bytes (HS256).");
        }
        if (SECRETOS_PUBLICOS.contains(secreto) && !jwt.permitirSecretoDeDesarrollo()) {
            throw new IllegalStateException("APP_JWT_SECRET es una clave pública del repositorio: genere una propia. "
                    + "Ver docs/CONFIGURAR_JWT.md.");
        }
        return secreto;
    }

    /** Genera el token del usuario con sus datos básicos como claims. */
    public String generar(UsuarioAutenticado usuario) {
        Instant ahora = Instant.now();
        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(usuario.getUsername())
                .claim("uid", usuario.getId())
                .claim("rol", usuario.getRol().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(vigencia)));
        if (usuario.getProfesionalId() != null) {
            builder.claim("profesionalId", usuario.getProfesionalId());
        }
        if (usuario.getEspecialidadId() != null) {
            builder.claim("especialidadId", usuario.getEspecialidadId());
        }
        return builder.signWith(clave).compact();
    }

    /** Nombre de usuario (subject) si el token es válido y no ha expirado. */
    public Optional<String> extraerUsuario(String token) {
        try {
            String subject = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Optional.ofNullable(subject);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public long segundosDeVigencia() {
        return vigencia.toSeconds();
    }
}
