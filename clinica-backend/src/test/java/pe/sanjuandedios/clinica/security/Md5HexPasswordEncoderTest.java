package pe.sanjuandedios.clinica.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Verificación de contraseñas MD5 de la clínica")
class Md5HexPasswordEncoderTest {

    private final Md5HexPasswordEncoder encoder = new Md5HexPasswordEncoder();

    @Test
    void aceptaLaClaveCuyoMd5CoincideConElGuardado() {
        // Vectores conocidos de MD5.
        assertThat(encoder.matches("abc", "900150983cd24fb0d6963f7d28e17f72")).isTrue();
        assertThat(encoder.matches("", "d41d8cd98f00b204e9800998ecf8427e")).isTrue();
    }

    @Test
    void ignoraMayusculasYEspaciosDelHashGuardado() {
        assertThat(encoder.matches("abc", "  900150983CD24FB0D6963F7D28E17F72 ")).isTrue();
    }

    @Test
    void rechazaUnaClaveDistinta() {
        assertThat(encoder.matches("abd", "900150983cd24fb0d6963f7d28e17f72")).isFalse();
        assertThat(encoder.matches("ABC", "900150983cd24fb0d6963f7d28e17f72")).isFalse();
    }

    @Test
    void rechazaHashesVaciosNulosOMalFormados() {
        assertThat(encoder.matches("abc", "")).isFalse();
        assertThat(encoder.matches("abc", null)).isFalse();
        assertThat(encoder.matches(null, "900150983cd24fb0d6963f7d28e17f72")).isFalse();
        assertThat(encoder.matches("abc", "900150983cd24fb0")).isFalse();
    }

    @Test
    void usaUtf8ParaLosCaracteresNoAscii() {
        // La ñ se codifica en UTF-8 (2 bytes), no en Latin-1 (1 byte): el hash esperado se calcula igual.
        assertThat(encoder.matches("contraseña", encoderMd5("contraseña"))).isTrue();
        String latin1 = org.springframework.util.DigestUtils.md5DigestAsHex(
                "contraseña".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        assertThat(encoder.matches("contraseña", latin1)).isFalse();
    }

    @Test
    void encodeSoloCalculaElMd5EnMemoria() {
        // Spring Security lo invoca para igualar tiempos cuando la cuenta no existe; no persiste nada.
        assertThat(encoder.encode("abc")).isEqualTo("900150983cd24fb0d6963f7d28e17f72");
        assertThat(encoder.matches("abc", encoder.encode("abc"))).isTrue();
    }

    private static String encoderMd5(String texto) {
        return org.springframework.util.DigestUtils.md5DigestAsHex(texto.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
