package pe.sanjuandedios.clinica.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.domain.Paciente;

@DisplayName("Reporte PDF: datos del paciente que la clínica puede no tener")
class ReportePdfServiceTest {

    @Test
    void conTodosLosDatosMuestraEdadSexoYFechaDeNacimiento() {
        Paciente p = Paciente.builder().nroHistoria("5001").fechaNac(LocalDate.now().minusYears(7).minusDays(1)).sexo("F").build();

        assertThat(ReportePdfService.lineaPaciente(p)).startsWith("5001 · 7 años · Femenino · Nac. ");
    }

    @Test
    void sinFechaDeNacimientoNiSexoSoloQuedaLaHistoriaYNoFallaConNulos() {
        Paciente p = Paciente.builder().nroHistoria("5006").build();

        assertThat(ReportePdfService.lineaPaciente(p)).isEqualTo("5006");
    }

    @Test
    void elApoderadoOmiteLaRelacionYElTelefonoQueFaltan() {
        Paciente completo = Paciente.builder().apoderadoNombre("Rosa").apoderadoRelacion("Madre").apoderadoTelefono("900 000 001").build();
        Paciente soloNombre = Paciente.builder().apoderadoNombre("Ana").build();

        assertThat(ReportePdfService.lineaApoderado(completo)).isEqualTo("Rosa (Madre) · 900 000 001");
        assertThat(ReportePdfService.lineaApoderado(soloNombre)).isEqualTo("Ana");
    }
}
