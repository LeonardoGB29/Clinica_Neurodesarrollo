package pe.sanjuandedios.clinica.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import pe.sanjuandedios.clinica.config.SeguridadProperties;

/**
 * Limita los intentos fallidos de inicio de sesión para frenar la adivinación de contraseñas. Cuenta los fallos de
 * los últimos {@code ventanaMinutos} por usuario + IP y por IP: al llegar al máximo, el login responde 429 hasta que
 * el fallo más antiguo salga de la ventana. Un login correcto borra los fallos de ese usuario en esa IP.
 *
 * <p>Los contadores viven en memoria: se reinician al reiniciar la API y, con varias instancias, cada una cuenta los
 * suyos. Nginx aplica además un límite de peticiones por IP al endpoint de login.
 */
@Component
public class LimiteIntentosLogin {

    /** A partir de este número de claves se limpian las que ya no tienen fallos vigentes. */
    private static final int LIMPIAR_DESDE = 10_000;

    private final Map<String, Deque<Instant>> fallos = new ConcurrentHashMap<>();
    private final int maxUsuario;
    private final int maxIp;
    private final Duration ventana;
    private final Clock clock;

    public LimiteIntentosLogin(SeguridadProperties props, Clock clock) {
        this.maxUsuario = props.login().maxIntentosUsuario();
        this.maxIp = props.login().maxIntentosIp();
        this.ventana = Duration.ofMinutes(props.login().ventanaMinutos());
        this.clock = clock;
    }

    /** Tiempo que falta para poder intentar de nuevo, o vacío si el intento está permitido. */
    public Optional<Duration> bloqueo(String ip, String usuario) {
        Instant ahora = clock.instant();
        Duration porUsuario = espera(claveUsuario(ip, usuario), maxUsuario, ahora);
        Duration porIp = espera(claveIp(ip), maxIp, ahora);
        Duration mayor = porUsuario.compareTo(porIp) >= 0 ? porUsuario : porIp;
        return mayor.isZero() ? Optional.empty() : Optional.of(mayor);
    }

    public void registrarFallo(String ip, String usuario) {
        Instant ahora = clock.instant();
        if (fallos.size() >= LIMPIAR_DESDE) {
            limpiar(ahora);
        }
        agregar(claveUsuario(ip, usuario), ahora);
        agregar(claveIp(ip), ahora);
    }

    public void registrarExito(String ip, String usuario) {
        fallos.remove(claveUsuario(ip, usuario));
    }

    private Duration espera(String clave, int maximo, Instant ahora) {
        Deque<Instant> registro = fallos.get(clave);
        if (registro == null) {
            return Duration.ZERO;
        }
        synchronized (registro) {
            descartarVencidos(registro, ahora);
            if (registro.size() < maximo) {
                return Duration.ZERO;
            }
            return Duration.between(ahora, registro.peekFirst().plus(ventana));
        }
    }

    private void agregar(String clave, Instant ahora) {
        Deque<Instant> registro = fallos.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (registro) {
            descartarVencidos(registro, ahora);
            registro.addLast(ahora);
        }
    }

    private void descartarVencidos(Deque<Instant> registro, Instant ahora) {
        Instant limite = ahora.minus(ventana);
        while (!registro.isEmpty() && !registro.peekFirst().isAfter(limite)) {
            registro.pollFirst();
        }
    }

    private void limpiar(Instant ahora) {
        fallos.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                descartarVencidos(e.getValue(), ahora);
                return e.getValue().isEmpty();
            }
        });
    }

    private static String claveUsuario(String ip, String usuario) {
        String nombre = usuario == null ? "" : usuario.trim().toLowerCase(Locale.ROOT);
        return "u|" + ip + "|" + nombre;
    }

    private static String claveIp(String ip) {
        return "ip|" + ip;
    }
}
