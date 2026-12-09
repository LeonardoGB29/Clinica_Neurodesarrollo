package pe.sanjuandedios.clinica.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.clinicadb.ClinicaUsuario;
import pe.sanjuandedios.clinica.clinicadb.ClinicaUsuarioRepository;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

@DisplayName("Usuario de la clínica en el filtro JWT: caché breve")
class ClinicaUserDetailsServiceTest {

    private final ClinicaUsuarioRepository repositorio = mock(ClinicaUsuarioRepository.class);

    private ClinicaUserDetailsService servicio(int segundos) {
        ClinicaProperties props = new ClinicaProperties(true, null, List.of(122), false, segundos);
        return new ClinicaUserDetailsService(repositorio, props);
    }

    private ClinicaUsuario usuario(String cuenta) {
        return new ClinicaUsuario(900001, cuenta, "0".repeat(32), "HUERTA LLANOS, DANIELA", "DH", 122, "TERAPIA OCUPACIONAL");
    }

    @Test
    void conVigenciaReutilizaElUsuarioSinVolverALaClinica() {
        when(repositorio.buscarPorCuenta(anyString())).thenAnswer(i -> Optional.of(usuario(i.getArgument(0))));
        var servicio = servicio(30);

        servicio.loadUserByUsername("dhuerta");
        servicio.loadUserByUsername("dhuerta");
        servicio.loadUserByUsername("dhuerta");

        verify(repositorio, times(1)).buscarPorCuenta("dhuerta");
    }

    @Test
    void sinVigenciaConsultaLaClinicaEnCadaPeticion() {
        when(repositorio.buscarPorCuenta(anyString())).thenAnswer(i -> Optional.of(usuario(i.getArgument(0))));
        var servicio = servicio(0);

        servicio.loadUserByUsername("dhuerta");
        servicio.loadUserByUsername("dhuerta");

        verify(repositorio, times(2)).buscarPorCuenta("dhuerta");
        assertThat(servicio.loadUserByUsername("dhuerta").getUsername()).isEqualTo("dhuerta");
    }
}
