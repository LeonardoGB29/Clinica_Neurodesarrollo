package pe.sanjuandedios.clinica.security;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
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
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.domain.Rol;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;

/**
 * Carga el usuario desde la BD de la clínica (solo lectura) y decide su rol con {@code tbl_espprofatencion}:
 * <ul>
 *   <li>cuentas de {@code app.clinica.cuentas-admin} (procesos y sistemas): ADMIN;</li>
 *   <li>especialidad de Neuropediatría: NEUROPEDIATRA;</li>
 *   <li>Terapia Ocupacional (122) y de Lenguaje (119): TERAPEUTA de esa especialidad;</li>
 *   <li>Psicología (96): TERAPEUTA de Terapia Conductual o de Aprendizaje, según lo asignado en {@code tea_profesional};</li>
 *   <li>cualquier otra: el usuario existe, pero no está autorizado.</li>
 * </ul>
 * La cuenta que no está en la clínica no existe ({@link UsernameNotFoundException}). La que existe sin autorización se
 * devuelve con su motivo, para responder "no autorizado" solo después de validar la contraseña.
 *
 * <p>El filtro JWT llama a este servicio en cada petición, por eso se reutiliza el usuario ya cargado unos segundos
 * ({@code app.clinica.cache-usuario-segundos}). Consecuencia: un cambio de contraseña o de estado en la clínica tarda
 * hasta ese tiempo en reflejarse.
 */
@Service
@ClinicaHabilitada
public class ClinicaUserDetailsService implements UserDetailsService {

    static final String NO_AUTORIZADO =
            "Usuario no autorizado: el sistema es solo para el personal del Centro de Neurodesarrollo.";
    static final String SIN_ESPECIALIDAD_ASIGNADA =
            "Aún no tiene asignada su especialidad (Terapia Conductual o de Aprendizaje). Pídala a Procesos.";

    /** Al llegar a este tamaño se descartan las entradas vencidas, para que la caché no crezca sin límite. */
    private static final int MAX_ENTRADAS = 500;

    private record Entrada(UsuarioAutenticado usuario, long venceNanos) {}

    private final ClinicaUsuarioRepository repositorio;
    private final ProfesionalRepository profesionales;
    private final ClinicaProperties props;
    private final long vigenciaNanos;
    private final ConcurrentMap<String, Entrada> cache = new ConcurrentHashMap<>();

    public ClinicaUserDetailsService(ClinicaUsuarioRepository repositorio, ProfesionalRepository profesionales,
                                     ClinicaProperties props) {
        this.repositorio = repositorio;
        this.profesionales = profesionales;
        this.props = props;
        this.vigenciaNanos = Duration.ofSeconds(Math.max(0, props.cacheUsuarioSegundos())).toNanos();
    }

    /** Olvida el usuario guardado (p. ej. al asignarle otra especialidad). */
    public void olvidar(String cuenta) {
        cache.remove(cuenta);
    }

    @Override
    public UserDetails loadUserByUsername(String cuenta) {
        long ahora = System.nanoTime();
        Entrada guardada = cache.get(cuenta);
        if (guardada != null && ahora - guardada.venceNanos() < 0) {
            return guardada.usuario();
        }
        ClinicaUsuario usuario = repositorio.buscarPorCuenta(cuenta)
                .orElseThrow(() -> new UsernameNotFoundException("El usuario no existe en la clínica."));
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

    private UsuarioAutenticado aUsuarioAutenticado(ClinicaUsuario u) {
        String persona = String.valueOf(u.personaCod());
        if (esAdmin(u.cuenta())) {
            return superusuario(u, Rol.ADMIN);
        }
        if (u.esNeuropediatra()) {
            return superusuario(u, Rol.NEUROPEDIATRA);
        }
        List<EspecialidadClinica> permitidas = u.especialidades().stream()
                .filter(e -> props.especialidades().contains(e.codigo()))
                .map(e -> EspecialidadClinica.deCodigo(e.codigo()))
                .flatMap(Optional::stream)
                .toList();
        Optional<EspecialidadClinica> terapia = permitidas.stream().filter(e -> e.idApi() != null).findFirst();
        if (terapia.isPresent()) {
            return terapeuta(u, persona, terapia.get().idApi());
        }
        if (permitidas.contains(EspecialidadClinica.PSICOLOGIA)) {
            Optional<String> asignada = profesionales.findById(persona)
                    .map(Profesional::getEspecialidad)
                    .map(e -> e.getId())
                    .filter(id -> id.equals(EspecialidadClinica.CONDUCTUAL) || id.equals(EspecialidadClinica.APRENDIZAJE));
            return asignada.map(id -> terapeuta(u, persona, id))
                    .orElseGet(() -> terapeuta(u, persona, null).noAutorizado(SIN_ESPECIALIDAD_ASIGNADA));
        }
        return terapeuta(u, persona, null).noAutorizado(NO_AUTORIZADO);
    }

    private boolean esAdmin(String cuenta) {
        return props.cuentasAdmin().stream().anyMatch(c -> c.trim().equalsIgnoreCase(cuenta));
    }

    private static UsuarioAutenticado superusuario(ClinicaUsuario u, Rol rol) {
        return new UsuarioAutenticado(String.valueOf(u.personaCod()), u.cuenta(), u.claveMd5(), rol, true, null, null,
                u.nombreCompleto(), u.iniciales());
    }

    private static UsuarioAutenticado terapeuta(ClinicaUsuario u, String persona, String especialidadId) {
        return new UsuarioAutenticado(persona, u.cuenta(), u.claveMd5(), Rol.TERAPEUTA, true, persona, especialidadId,
                u.nombreCompleto(), u.iniciales());
    }
}
