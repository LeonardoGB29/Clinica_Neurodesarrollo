package pe.sanjuandedios.clinica.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Verifica contraseñas guardadas por la clínica como MD5 hexadecimal (32 caracteres).
 * La comparación es de tiempo constante.
 *
 * <p>{@link #encode} solo calcula el MD5 en memoria (Spring Security lo usa para igualar los tiempos de respuesta cuando
 * la cuenta no existe). Esta API nunca guarda contraseñas: la BD de la clínica es de solo lectura.
 */
public class Md5HexPasswordEncoder implements PasswordEncoder {

    @Override
    public String encode(CharSequence rawPassword) {
        return md5Hex(rawPassword.toString());
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        byte[] calculado = md5Hex(rawPassword.toString()).getBytes(StandardCharsets.US_ASCII);
        byte[] guardado = encodedPassword.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(calculado, guardado);
    }

    private static String md5Hex(String texto) {
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(md5.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 no está disponible en esta JVM", e);
        }
    }
}
