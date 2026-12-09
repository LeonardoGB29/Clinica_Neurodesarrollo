package pe.sanjuandedios.clinica.web.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.InternalAuthenticationServiceException;

@DisplayName("Errores cuando la BD de la clínica no responde")
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/agenda");

    @Test
    void unaBaseCaidaResponde503() {
        var problema = handler.baseNoDisponible(new CannotGetJdbcConnectionException("sin conexión"), request);

        assertThat(problema.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
        assertThat(problema.getTitle()).isEqualTo("Servicio no disponible");
    }

    @Test
    void elLoginConLaBaseCaidaResponde503EnVezDe401() {
        var ex = new InternalAuthenticationServiceException("fallo", new CannotGetJdbcConnectionException("sin conexión"));

        assertThat(handler.falloInternoDeAutenticacion(ex, request).getStatus())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    }

    @Test
    void otroFalloInternoDelLoginEsUn500PorqueNoEsUnaCredencialInvalida() {
        var ex = new InternalAuthenticationServiceException("fallo", new IllegalStateException("otro"));

        assertThat(handler.falloInternoDeAutenticacion(ex, request).getStatus())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
    }
}
