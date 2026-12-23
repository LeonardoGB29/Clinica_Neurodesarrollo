package pe.sanjuandedios.clinica.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import pe.sanjuandedios.clinica.clinicadb.ClinicaUsuario;
import pe.sanjuandedios.clinica.clinicadb.ClinicaUsuarioRepository;
import pe.sanjuandedios.clinica.config.ClinicaProperties;
import pe.sanjuandedios.clinica.domain.Especialidad;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.domain.Rol;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;

@DisplayName("Usuario de la clínica: rol según tbl_espprofatencion y caché breve")
class ClinicaUserDetailsServiceTest {

    private static final ClinicaUsuario.Especialidad TO = new ClinicaUsuario.Especialidad(122, "TERAPIA OCUPACIONAL");
    private static final ClinicaUsuario.Especialidad TL = new ClinicaUsuario.Especialidad(119, "TERAPIA DE LENGUAJE");
    private static final ClinicaUsuario.Especialidad PSICOLOGIA = new ClinicaUsuario.Especialidad(96, "PSICOLOGIA");
    private static final ClinicaUsuario.Especialidad MEDICINA = new ClinicaUsuario.Especialidad(100, "MEDICINA GENERAL");
    private static final ClinicaUsuario.Especialidad NEURO = new ClinicaUsuario.Especialidad(72, "NEUROLOGIA PEDIATRICA");
    private static final ClinicaUsuario.Especialidad FISICA_NEURO = new ClinicaUsuario.Especialidad(121, "TERAPIA FÍSICA EN NEUROPEDIATRÍA");

    private final ClinicaUsuarioRepository repositorio = mock(ClinicaUsuarioRepository.class);
    private final ProfesionalRepository profesionales = mock(ProfesionalRepository.class);

    private ClinicaUserDetailsService servicio(int segundos) {
        ClinicaProperties props = new ClinicaProperties(true, List.of(96, 119, 122), List.of("procesos"), false, segundos);
        return new ClinicaUserDetailsService(repositorio, profesionales, props);
    }

    private void existe(String cuenta, ClinicaUsuario.Especialidad... especialidades) {
        when(repositorio.buscarPorCuenta(cuenta)).thenReturn(Optional.of(
                new ClinicaUsuario(900001, cuenta, "0".repeat(32), "HUERTA LLANOS, DANIELA", "DH", List.of(especialidades))));
    }

    private UsuarioAutenticado cargar(String cuenta) {
        return (UsuarioAutenticado) servicio(0).loadUserByUsername(cuenta);
    }

    @Test
    void terapiaOcupacionalYLenguajeSonTerapeutasDeSuEspecialidad() {
        existe("dhuerta", TO);
        existe("hcornejo", TL);

        assertThat(cargar("dhuerta")).extracting(UsuarioAutenticado::getRol, UsuarioAutenticado::getEspecialidadId,
                UsuarioAutenticado::getMotivoNoAutorizado).containsExactly(Rol.TERAPEUTA, "TO", null);
        assertThat(cargar("hcornejo").getEspecialidadId()).isEqualTo("TL");
    }

    @Test
    void elPsicologoEntraConLaEspecialidadAsignadaYSinEllaNoEstaAutorizado() {
        existe("rtello", PSICOLOGIA);
        when(profesionales.findById("900001")).thenReturn(Optional.empty());

        assertThat(cargar("rtello").getMotivoNoAutorizado()).contains("Conductual o de Aprendizaje");

        Profesional asignado = Profesional.builder().id("900001")
                .especialidad(Especialidad.builder().id("CO").build()).build();
        when(profesionales.findById("900001")).thenReturn(Optional.of(asignado));

        assertThat(cargar("rtello")).extracting(UsuarioAutenticado::getRol, UsuarioAutenticado::getEspecialidadId,
                UsuarioAutenticado::getMotivoNoAutorizado).containsExactly(Rol.TERAPEUTA, "CO", null);
    }

    @Test
    void neuropediatriaYCuentasAdminSonSuperusuariosSinProfesional() {
        existe("nrivas", NEURO);
        existe("procesos");

        UsuarioAutenticado neuro = cargar("nrivas");
        UsuarioAutenticado admin = cargar("procesos");

        assertThat(neuro.getRol()).isEqualTo(Rol.NEUROPEDIATRA);
        assertThat(admin.getRol()).isEqualTo(Rol.ADMIN);
        assertThat(List.of(neuro, admin)).allSatisfy(u -> {
            assertThat(u.esSuperusuario()).isTrue();
            assertThat(u.tieneProfesional()).isFalse();
            assertThat(u.getMotivoNoAutorizado()).isNull();
        });
    }

    @Test
    void otraEspecialidadNoEstaAutorizadaYLaCuentaInexistenteNoExiste() {
        existe("klanda", MEDICINA);
        existe("sinesp");
        existe("fisio", FISICA_NEURO);
        when(repositorio.buscarPorCuenta("nadie")).thenReturn(Optional.empty());

        assertThat(cargar("klanda").getMotivoNoAutorizado()).startsWith("Usuario no autorizado");
        assertThat(cargar("fisio").getMotivoNoAutorizado()).startsWith("Usuario no autorizado");
        assertThat(cargar("sinesp").getMotivoNoAutorizado()).startsWith("Usuario no autorizado");
        assertThatThrownBy(() -> cargar("nadie")).isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void conVigenciaReutilizaElUsuarioSinVolverALaClinica() {
        when(repositorio.buscarPorCuenta(anyString())).thenAnswer(i -> Optional.of(
                new ClinicaUsuario(900001, i.getArgument(0), "0".repeat(32), "HUERTA LLANOS, DANIELA", "DH", List.of(TO))));
        var servicio = servicio(30);

        servicio.loadUserByUsername("dhuerta");
        servicio.loadUserByUsername("dhuerta");
        servicio.loadUserByUsername("dhuerta");

        verify(repositorio, times(1)).buscarPorCuenta("dhuerta");
    }

    @Test
    void sinVigenciaConsultaLaClinicaEnCadaPeticion() {
        existe("dhuerta", TO);
        var servicio = servicio(0);

        servicio.loadUserByUsername("dhuerta");
        servicio.loadUserByUsername("dhuerta");

        verify(repositorio, times(2)).buscarPorCuenta("dhuerta");
        assertThat(servicio.loadUserByUsername("dhuerta").getUsername()).isEqualTo("dhuerta");
    }
}
