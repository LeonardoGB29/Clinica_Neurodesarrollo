package pe.sanjuandedios.clinica.clinicadb;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Nombres de persona de la clínica")
class NombresPersonaTest {

    @Test
    void armaApellidosYNombreComoLaConsultaDeLaClinica() {
        assertThat(NombresPersona.completo("HUERTA", "LLANOS", "DANIELA")).isEqualTo("HUERTA LLANOS, DANIELA");
    }

    @Test
    void unApellidoMaternoNuloOVacioNoAnulaElNombre() {
        assertThat(NombresPersona.completo("ESPINOZA", null, "FIORELLA")).isEqualTo("ESPINOZA, FIORELLA");
        assertThat(NombresPersona.completo("ESPINOZA", "  ", "FIORELLA")).isEqualTo("ESPINOZA, FIORELLA");
    }

    @Test
    void sinApellidosOSinNombreQuedaLoQueHay() {
        assertThat(NombresPersona.completo(null, null, "FIORELLA")).isEqualTo("FIORELLA");
        assertThat(NombresPersona.completo("ESPINOZA", "ROJAS", null)).isEqualTo("ESPINOZA ROJAS");
        assertThat(NombresPersona.completo(null, null, null)).isEmpty();
    }

    @Test
    void colapsaEspaciosSobrantes() {
        assertThat(NombresPersona.completo(" DE   LA ROSA ", "ROJAS", " ANA  LUCIA ")).isEqualTo("DE LA ROSA ROJAS, ANA LUCIA");
    }

    @Test
    void inicialesSonLaDelNombreMasLaDelApellidoPaterno() {
        assertThat(NombresPersona.iniciales("HUERTA", "DanielA")).isEqualTo("DH");
        assertThat(NombresPersona.iniciales(null, "FIORELLA")).isEqualTo("F");
        assertThat(NombresPersona.iniciales(null, null)).isEmpty();
    }
}
