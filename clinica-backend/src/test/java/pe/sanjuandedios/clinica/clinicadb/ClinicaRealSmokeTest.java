package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

/**
 * Prueba de humo contra la BD REAL de la clínica (solo desde su red): verifica que el driver JDBC habla con PostgreSQL 9.1
 * y que las dos consultas funcionan. SOLO LECTURA: únicamente SELECT/SHOW; no intenta escribir nada.
 *
 * <p>Se omite salvo que {@code CLINICA_REAL_SMOKE=1} y estén definidas {@code CLINICA_DB_HOST/PORT/NAME/USER/PASSWORD}
 * y {@code CLINICA_SMOKE_CUENTA} (una cuenta de usuario de la clínica con especialidad admitida), p. ej.
 * {@code docker run --env-file clinica-backend/.env -e CLINICA_REAL_SMOKE=1 -e CLINICA_SMOKE_CUENTA=... ...}.
 *
 * <p>No hay cuentas, códigos ni nombres reales en el repositorio: la cuenta viene del entorno, el código de persona y la
 * especialidad salen de la propia consulta, y las aserciones solo comparan formas, códigos y conteos (no se imprime nada).
 */
@EnabledIfEnvironmentVariable(named = "CLINICA_REAL_SMOKE", matches = "1")
@DisplayName("Humo contra la BD real de la clínica (solo lectura)")
class ClinicaRealSmokeTest {

    private static final List<Integer> ESPECIALIDADES = List.of(96, 116, 119, 122);

    private static ClinicaDb db;
    private static ClinicaUsuarioRepository usuarios;
    private static ClinicaAgendaRepository agenda;
    private static String cuenta;
    private static ClinicaUsuario usuario;

    @BeforeAll
    static void conectar() {
        cuenta = System.getenv("CLINICA_SMOKE_CUENTA");
        assumeTrue(cuenta != null && !cuenta.isBlank(), "Defina CLINICA_SMOKE_CUENTA con una cuenta real de la clínica");
        var ds = new ClinicaProperties.Datasource(
                System.getenv("CLINICA_DB_HOST"),
                Integer.parseInt(System.getenv().getOrDefault("CLINICA_DB_PORT", "5433")),
                System.getenv("CLINICA_DB_NAME"),
                System.getenv("CLINICA_DB_USER"),
                System.getenv("CLINICA_DB_PASSWORD"),
                2);
        db = ClinicaDb.conectar(ds);
        var props = new ClinicaProperties(true, ds, ESPECIALIDADES, false, 0);
        usuarios = new ClinicaUsuarioRepository(db, props);
        agenda = new ClinicaAgendaRepository(db, props);
        usuario = usuarios.buscarPorCuenta(cuenta).orElse(null);
    }

    @AfterAll
    static void cerrar() {
        if (db != null) {
            db.close();
        }
    }

    @Test
    void laSesionEsDeSoloLectura() {
        var jdbc = db.jdbc().getJdbcOperations();

        assertThat(jdbc.queryForObject("SHOW transaction_read_only", String.class)).isEqualTo("on");
        assertThat(jdbc.queryForObject("SHOW server_version", String.class)).startsWith("9.1");
    }

    @Test
    void laConsultaDeUsuarioEncuentraLaCuenta() {
        assertThat(usuario).as("la cuenta de CLINICA_SMOKE_CUENTA debe existir con una especialidad admitida").isNotNull();

        assertThat(usuario.personaCod()).isPositive();
        assertThat(ESPECIALIDADES).contains(usuario.especialidadCod());
        assertThat(usuario.claveMd5()).matches("[0-9a-f]{32}");
        assertThat(usuario.nombreCompleto()).contains(",");
        assertThat(usuario.iniciales()).isNotBlank();
        assertThat(usuario.toString()).doesNotContain(usuario.claveMd5());
    }

    @Test
    void laCuentaInexistenteNoDevuelveNada() {
        assertThat(usuarios.buscarPorCuenta("cuenta-que-no-existe-xyz")).isEmpty();
    }

    @Test
    void sinLaEspecialidadDeLaCuentaEnElFiltroNoEntra() {
        assumeTrue(usuario != null);
        var otras = ESPECIALIDADES.stream().filter(e -> e != usuario.especialidadCod()).toList();
        var props = new ClinicaProperties(true, null, otras, false, 0);

        assertThat(new ClinicaUsuarioRepository(db, props).buscarPorCuenta(cuenta)).isEmpty();
    }

    @Test
    void laAgendaDeUnDiaVieneOrdenadaYSoloDeEseProfesional() {
        assumeTrue(usuario != null);
        var dia = primerDiaConSesiones();
        assumeFalse(dia == null, "La cuenta no tiene sesiones programadas en los próximos 60 días");

        var sesiones = agenda.sesionesDelDia(usuario.personaCod(), dia);

        assertThat(sesiones).isNotEmpty();
        assertThat(sesiones).allSatisfy(s -> {
            assertThat(s.fechaProgramada().toLocalDate()).isEqualTo(dia);
            assertThat(s.especialidadCod()).isEqualTo(usuario.especialidadCod());
            assertThat(s.profesionalNombre()).isNotBlank();
        });
        assertThat(sesiones).extracting(SesionAgenda::fechaProgramada).isSorted();
    }

    @Test
    void elConteoPorDiaCoincideConLaListaDelDia() {
        assumeTrue(usuario != null);
        var dia = primerDiaConSesiones();
        assumeFalse(dia == null, "La cuenta no tiene sesiones programadas en los próximos 60 días");

        var sesiones = agenda.sesionesDelDia(usuario.personaCod(), dia);
        var conteo = agenda.contarPorDia(usuario.personaCod(), dia, dia);

        assertThat(conteo).singleElement().satisfies(d -> {
            assertThat(d.dia()).isEqualTo(dia);
            assertThat(d.total()).isEqualTo(sesiones.size());
        });
    }

    @Test
    void elPacienteDeLaAgendaSeLeeConLosDatosDeLaFicha() {
        assumeTrue(usuario != null);
        var dia = primerDiaConSesiones();
        assumeFalse(dia == null, "La cuenta no tiene sesiones programadas en los próximos 60 días");
        var pacientes = new ClinicaPacienteRepository(db, new ClinicaProperties(true, null, ESPECIALIDADES, false, 0));

        var paciente = pacientes.buscar(agenda.sesionesDelDia(usuario.personaCod(), dia).get(0).pacienteCod()).orElseThrow();

        assertThat(paciente.nombreCompleto()).contains(",");
        assertThat(paciente.iniciales()).isNotBlank();
        assertThat(paciente.sexo()).isIn("M", "F", null);   // otro código de la clínica llegaría como null
        assertThat(pacientes.buscar(-1)).isEmpty();
    }

    /** Primer día, desde hoy y dentro de 60 días, en que el profesional tiene sesiones; {@code null} si no hay. */
    private static LocalDate primerDiaConSesiones() {
        var hoy = LocalDate.now();
        return agenda.contarPorDia(usuario.personaCod(), hoy, hoy.plusDays(60)).stream()
                .map(ClinicaAgendaRepository.DiaConteo::dia)
                .min(LocalDate::compareTo)
                .orElse(null);
    }
}
