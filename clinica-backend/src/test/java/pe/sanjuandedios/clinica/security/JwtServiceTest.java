package pe.sanjuandedios.clinica.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.config.SeguridadProperties;
import pe.sanjuandedios.clinica.domain.Rol;

@DisplayName("JWT: clave secreta, firma y vigencia (ver docs/CONFIGURAR_JWT.md)")
class JwtServiceTest {

    private static final UsuarioAutenticado USUARIO =
            new UsuarioAutenticado("usr-001", "mquispe", "hash", Rol.TERAPEUTA, true, "prof-017", "TO");
    private static final String SECRETO = "a".repeat(40);

    private static JwtService servicio(String secreto, long minutos) {
        return new JwtService(new SeguridadProperties.Jwt(secreto, minutos, true));
    }

    @Test
    void unSecretoDeMenosDe32BytesImpideArrancar() {
        assertThatThrownBy(() -> servicio("a".repeat(31), 60))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("al menos 32 bytes");
        servicio("a".repeat(32), 60);   // 32 bytes exactos sí sirve
    }

    @Test
    void sinSecretoLaApiNoArranca() {
        assertThatThrownBy(() -> new JwtService(new SeguridadProperties.Jwt("", 60, false)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_JWT_SECRET");
        assertThatThrownBy(() -> new JwtService(new SeguridadProperties.Jwt(null, 60, false)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void lasClavesPublicasDelRepositorioSoloSeAceptanSiSePermitenExpresamente() {
        for (String publica : JwtService.SECRETOS_PUBLICOS) {
            assertThatThrownBy(() -> new JwtService(new SeguridadProperties.Jwt(publica, 60, false)))
                    .as(publica)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("clave pública");
            new JwtService(new SeguridadProperties.Jwt(publica, 60, true));
        }
    }

    @Test
    void elLargoSeCuentaEnBytesNoEnCaracteres() {
        // 20 letras "ñ" son 20 caracteres pero 40 bytes en UTF-8.
        assertThat("ñ".repeat(20).getBytes(StandardCharsets.UTF_8)).hasSize(40);
        servicio("ñ".repeat(20), 60);
        assertThatThrownBy(() -> servicio("ñ".repeat(15), 60)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void elTokenEmitidoIdentificaAlUsuarioMientrasNoExpire() {
        JwtService jwt = servicio(SECRETO, 60);

        assertThat(jwt.extraerUsuario(jwt.generar(USUARIO))).contains("mquispe");
        assertThat(jwt.segundosDeVigencia()).isEqualTo(3600);
    }

    @Test
    void unTokenFirmadoConOtroSecretoSeRechaza() {
        String deOtroServidor = servicio("b".repeat(40), 60).generar(USUARIO);

        assertThat(servicio(SECRETO, 60).extraerUsuario(deOtroServidor)).isEmpty();
    }

    @Test
    void alCambiarElSecretoLosTokensAnterioresDejanDeValer() {
        String antes = servicio(SECRETO, 60).generar(USUARIO);

        assertThat(servicio("c".repeat(40), 60).extraerUsuario(antes)).isEmpty();
    }

    @Test
    void unTokenVencidoSeRechaza() {
        JwtService jwt = servicio(SECRETO, -1);

        assertThat(jwt.extraerUsuario(jwt.generar(USUARIO))).isEmpty();
    }

    @Test
    void unTextoQueNoEsUnTokenSeRechazaSinFallar() {
        JwtService jwt = servicio(SECRETO, 60);

        assertThat(jwt.extraerUsuario("no-es-un-jwt")).isEmpty();
        assertThat(jwt.extraerUsuario("")).isEmpty();
    }

    @Test
    void elAlgoritmoDeFirmaDependeDelLargoDelSecreto() {
        assertThat(algoritmo(servicio("a".repeat(32), 60))).isEqualTo("HS256");
        assertThat(algoritmo(servicio("a".repeat(48), 60))).isEqualTo("HS384");
        assertThat(algoritmo(servicio("a".repeat(64), 60))).isEqualTo("HS512");
    }

    /**
     * Es la comprobación 5c del manual: un token armado a mano (HS256 con la clave pública de desarrollo) solo lo acepta
     * un servidor que siga usando esa clave. Si esta prueba falla, el procedimiento del manual dejó de ser válido.
     */
    @Test
    void elTokenArmadoComoEnElManualSoloLoAceptaLaClaveDeDesarrollo() throws Exception {
        String claveDeDesarrollo = "clinica-san-juan-de-dios-neurodesarrollo-jwt-secreto-desarrollo-2026";
        String falsificado = tokenArmadoAMano("mquispe", claveDeDesarrollo);

        assertThat(servicio(claveDeDesarrollo, 60).extraerUsuario(falsificado)).contains("mquispe");
        assertThat(servicio("d".repeat(64), 60).extraerUsuario(falsificado)).isEmpty();
    }

    private static String tokenArmadoAMano(String usuario, String secreto) throws Exception {
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        String cabecera = base64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String cuerpo = base64.encodeToString(("{\"sub\":\"" + usuario + "\",\"exp\":" + (Instant.now().getEpochSecond() + 300) + "}")
                .getBytes(StandardCharsets.UTF_8));
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String firma = base64.encodeToString(hmac.doFinal((cabecera + "." + cuerpo).getBytes(StandardCharsets.UTF_8)));
        return cabecera + "." + cuerpo + "." + firma;
    }

    private static String algoritmo(JwtService jwt) {
        String cabecera = jwt.generar(USUARIO).split("\\.")[0];
        String json = new String(Base64.getUrlDecoder().decode(cabecera), StandardCharsets.UTF_8);
        return json.replaceAll(".*\"alg\"\\s*:\\s*\"(HS\\d+)\".*", "$1");
    }
}
