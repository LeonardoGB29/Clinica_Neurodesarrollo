package pe.sanjuandedios.clinica.security;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import pe.sanjuandedios.clinica.clinicadb.ClinicaUsuario;
import pe.sanjuandedios.clinica.clinicadb.ClinicaUsuarioRepository;
import pe.sanjuandedios.clinica.clinicadb.EspecialidadClinica;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.config.ClinicaProperties;
import pe.sanjuandedios.clinica.domain.Rol;

/**
 * Carga el usuario desde la BD de la clínica (solo lectura). La clínica no guarda un rol: Psicología (96) es
 * {@link Rol#PSICOLOGO} y el resto de especialidades {@link Rol#TERAPEUTA}. Coordinación y Sistemas no salen de esta
 * consulta; solo existen en el modo local.
 *
 * <p>El filtro JWT llama a este servicio en cada petición, por eso se reutiliza el usuario ya cargado unos segundos
 * ({@code app.clinica.cache-usuario-segundos}). Consecuencia: un cambio de contraseña o de estado en la clínica tarda
 * hasta ese tiempo en reflejarse.
 */
@Service
@ClinicaHabilitada
public class ClinicaUserDetailsService implements UserDetailsService {

    /** Al llegar a este tamaño se descartan las entradas vencidas, para que la caché no crezca sin límite. */
    private static final int MAX_ENTRADAS = 500;

    private record Entrada(UsuarioAutenticado usuario, long venceNanos) {}

    private final ClinicaUsuarioRepository repositorio;
    private final long vigenciaNanos;
    private final ConcurrentMap<String, Entrada> cache = new ConcurrentHashMap<>();

    public ClinicaUserDetailsService(ClinicaUsuarioRepository repositorio, ClinicaProperties props) {
        this.repositorio = repositorio;
        this.vigenciaNanos = Duration.ofSeconds(Math.max(0, props.cacheUsuarioSegundos())).toNanos();
    }

    @Override
    public UserDetails loadUserByUsername(String cuenta) {
        long ahora = System.nanoTime();
        Entrada guardada = cache.get(cuenta);
        if (guardada != null && ahora - guardada.venceNanos() < 0) {
            return guardada.usuario();
        }
        ClinicaUsuario usuario = repositorio.buscarPorCuenta(cuenta)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + cuenta));
        UsuarioAutenticado autenticado = aUsuarioAutenticado(usuario);
        if (vigenciaNanos > 0) {
            if (cache.size() >= MAX_ENTRADAS) {
                cache.values().removeIf(e -> ahora - e.venceNanos() >= 0);   // solo quedan las vigentes
            }
            cache.put(cuenta, new Entrada(autenticado, ahora + vigenciaNanos));
        } else {
            cache.remove(cuenta);
        }
        return autenticado;
    }

    private static UsuarioAutenticado aUsuarioAutenticado(ClinicaUsuario u) {
        boolean psicologia = u.especialidadCod() == EspecialidadClinica.PSICOLOGIA.codigo();
        String persona = String.valueOf(u.personaCod());
        return new UsuarioAutenticado(
                persona,
                u.cuenta(),
                u.claveMd5(),
                psicologia ? Rol.PSICOLOGO : Rol.TERAPEUTA,
                true,
                persona,
                EspecialidadClinica.idApiDe(u.especialidadCod()),
                u.nombreCompleto(),
                u.iniciales());
    }
}
