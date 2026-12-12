package pe.sanjuandedios.clinica.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.sanjuandedios.clinica.domain.Paciente;

@DisplayName("Reporte PDF: datos del paciente que la clínica puede no tener")
class ReportePdfServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 12);

    @Test
    void conTodosLosDatosMuestraEdadSexoYFechaDeNacimiento() {
        Paciente p = Paciente.builder().nroHistoria("5001").fechaNac(HOY.minusYears(7).minusDays(1)).sexo("F").build();

        assertThat(ReportePdfService.lineaPaciente(p, HOY)).startsWith("5001 · 7 años · Femenino · Nac. ");
    }

    @Test
    void laEdadDependeDelDiaQueSeLeDaNoDelRelojDelServidor() {
        Paciente p = Paciente.builder().nroHistoria("5002").fechaNac(LocalDate.of(2019, 1, 1)).build();

        assertThat(ReportePdfService.lineaPaciente(p, LocalDate.of(2025, 12, 31))).startsWith("5002 · 6 años");
        assertThat(ReportePdfService.lineaPaciente(p, LocalDate.of(2026, 1, 1))).startsWith("5002 · 7 años");
    }

    @Test
    void sinFechaDeNacimientoNiSexoSoloQuedaLaHistoriaYNoFallaConNulos() {
        Paciente p = Paciente.builder().nroHistoria("5006").build();

        assertThat(ReportePdfService.lineaPaciente(p, HOY)).isEqualTo("5006");
    }

    @Test
    void elApoderadoOmiteLaRelacionYElTelefonoQueFaltan() {
        Paciente completo = Paciente.builder().apoderadoNombre("Rosa").apoderadoRelacion("Madre").apoderadoTelefono("900 000 001").build();
        Paciente soloNombre = Paciente.builder().apoderadoNombre("Ana").build();

        assertThat(ReportePdfService.lineaApoderado(completo)).isEqualTo("Rosa (Madre) · 900 000 001");
        assertThat(ReportePdfService.lineaApoderado(soloNombre)).isEqualTo("Ana");
    }
}
