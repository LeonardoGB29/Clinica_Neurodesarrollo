package pe.sanjuandedios.clinica.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.config.SeguridadProperties;

@DisplayName("Límite de intentos fallidos de login")
class LimiteIntentosLoginTest {

    private static final String IP = "10.0.0.7";

    private Instant ahora = Instant.parse("2026-12-12T15:00:00Z");
    private final Clock reloj = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    };

    private final LimiteIntentosLogin limite = new LimiteIntentosLogin(
            new SeguridadProperties(null, new SeguridadProperties.Login(3, 5, 15)), reloj);

    private void fallar(String usuario, int veces) {
        for (int i = 0; i < veces; i++) {
            limite.registrarFallo(IP, usuario);
            ahora = ahora.plusSeconds(1);
        }
    }

    @Test
    void bloqueaAlUsuarioAlLlegarAlMaximoDeFallos() {
        fallar("mquispe", 2);
        assertThat(limite.bloqueo(IP, "mquispe")).isEmpty();
        fallar("mquispe", 1);
        assertThat(limite.bloqueo(IP, "MQuispe ")).isPresent();
        assertThat(limite.bloqueo("10.0.0.8", "mquispe")).as("otra IP").isEmpty();
    }

    @Test
    void elBloqueoTerminaCuandoElPrimerFalloSaleDeLaVentana() {
        fallar("mquispe", 3);
        Duration espera = limite.bloqueo(IP, "mquispe").orElseThrow();
        assertThat(espera).isLessThanOrEqualTo(Duration.ofMinutes(15));
        ahora = ahora.plus(espera);
        assertThat(limite.bloqueo(IP, "mquispe")).isEmpty();
    }

    @Test
    void unLoginCorrectoBorraLosFallosDelUsuario() {
        fallar("mquispe", 2);
        limite.registrarExito(IP, "mquispe");
        fallar("mquispe", 2);
        assertThat(limite.bloqueo(IP, "mquispe")).isEmpty();
    }

    @Test
    void bloqueaLaIpQueProbaraMuchosUsuarios() {
        fallar("a", 2);
        fallar("b", 2);
        assertThat(limite.bloqueo(IP, "c")).isEmpty();
        fallar("c", 1);
        assertThat(limite.bloqueo(IP, "d")).as("usuario nunca intentado, misma IP").isPresent();
    }
}
