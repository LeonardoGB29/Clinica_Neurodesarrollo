package pe.sanjuandedios.clinica.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.domain.EstadoCita;

@DisplayName("Agenda de la clínica: estado de la sesión")
class AgendaClinicaServiceTest {

    @Test
    void laAsistenciaDeLaClinicaDefineElEstado() {
        assertThat(AgendaClinicaService.estadoDe(0)).isEqualTo(EstadoCita.PROGRAMADA);
        assertThat(AgendaClinicaService.estadoDe(1)).isEqualTo(EstadoCita.ATENDIDA);
        assertThat(AgendaClinicaService.estadoDe(2)).isEqualTo(EstadoCita.CANCELADA);
    }

    @Test
    void unValorDesconocidoONuloSeTrataComoPendiente() {
        assertThat(AgendaClinicaService.estadoDe(null)).isEqualTo(EstadoCita.PROGRAMADA);
        assertThat(AgendaClinicaService.estadoDe(7)).isEqualTo(EstadoCita.PROGRAMADA);
    }
}
