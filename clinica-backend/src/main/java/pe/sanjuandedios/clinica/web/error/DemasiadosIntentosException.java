package pe.sanjuandedios.clinica.web.error;

import java.time.Duration;
import lombok.Getter;

/** 429 – demasiados inicios de sesión fallidos; se puede reintentar pasado {@link #getEspera()}. */
@Getter
public class DemasiadosIntentosException extends RuntimeException {

    private final Duration espera;

    public DemasiadosIntentosException(Duration espera) {
        super("Demasiados intentos fallidos. Intente de nuevo en %d minuto(s).".formatted(minutos(espera)));
        this.espera = espera;
    }

    /** Segundos para la cabecera Retry-After (al menos 1). */
    public long segundos() {
        return Math.max(1, (espera.toMillis() + 999) / 1000);
    }

    private static long minutos(Duration espera) {
        return Math.max(1, (espera.toSeconds() + 59) / 60);
    }
}
