package pe.sanjuandedios.clinica;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.TimeZone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.config.ClockConfig;

@DisplayName("Zona horaria de la aplicación: siempre Lima")
class ZonaHorariaTest {

    @Test
    void alArrancarLaZonaPorDefectoDeLaJvmEsLimaAunqueElServidorEsteEnUtc() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

            ClinicaBackendApplication.fijarZonaHoraria();

            assertThat(TimeZone.getDefault().getID()).isEqualTo("America/Lima");
            assertThat(LocalDate.now(Clock.fixed(Instant.parse("2026-01-01T03:30:00Z"), TimeZone.getDefault().toZoneId())))
                    .isEqualTo(LocalDate.of(2025, 12, 31));
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    void elRelojDeLaAplicacionMarcaLaHoraDeLima() {
        Clock reloj = new ClockConfig().clock();

        assertThat(reloj.getZone().getId()).isEqualTo("America/Lima");
        // Lima no tiene horario de verano: siempre UTC-5.
        assertThat(reloj.getZone().getRules().getOffset(Instant.parse("2026-07-01T12:00:00Z")).getTotalSeconds())
                .isEqualTo(-5 * 3600);
    }
}
