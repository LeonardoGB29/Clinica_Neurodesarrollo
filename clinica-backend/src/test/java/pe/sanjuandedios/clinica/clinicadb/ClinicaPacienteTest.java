package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Sexo del paciente según la clínica")
class ClinicaPacienteTest {

    @Test
    void reconoceMasculinoYFemeninoSinImportarCajaNiEspacios() {
        assertThat(ClinicaPaciente.sexoDe("M")).isEqualTo("M");
        assertThat(ClinicaPaciente.sexoDe("f")).isEqualTo("F");
        assertThat(ClinicaPaciente.sexoDe(" Masculino ")).isEqualTo("M");
        assertThat(ClinicaPaciente.sexoDe("FEMENINO")).isEqualTo("F");
    }

    @Test
    void cualquierOtroCodigoSeTrataComoDesconocido() {
        assertThat(ClinicaPaciente.sexoDe("X")).isNull();
        assertThat(ClinicaPaciente.sexoDe("1")).isNull();
        assertThat(ClinicaPaciente.sexoDe("")).isNull();
        assertThat(ClinicaPaciente.sexoDe("  ")).isNull();
        assertThat(ClinicaPaciente.sexoDe(null)).isNull();
    }
}
