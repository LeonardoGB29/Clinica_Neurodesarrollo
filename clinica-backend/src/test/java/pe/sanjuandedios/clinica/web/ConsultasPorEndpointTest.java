package pe.sanjuandedios.clinica.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.sanjuandedios.clinica.BdDePrueba;

/**
 * Cuántas sentencias SQL lanza cada endpoint de lectura (estadísticas de Hibernate, modo local con datos semilla).
 * Sirve para detectar consultas N+1: el número de sentencias NO debe crecer con la cantidad de filas (citas, sesiones,
 * objetivos…); los topes fijan el valor actual con un poco de margen.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.clinica.enabled=false", "spring.jpa.properties.hibernate.generate_statistics=true"})
@Testcontainers(disabledWithoutDocker = true)
class ConsultasPorEndpointTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void conexion(DynamicPropertyRegistry registry) {
        BdDePrueba.conectar(registry, POSTGRES, BdDePrueba.MIGRACIONES_DE_DESARROLLO);
    }

    private static final String PACIENTE = "pac-0231";
    private static final String CICLO = "cic-2026-TO-0231-03";

    @Autowired
    TestRestTemplate rest;
    @Autowired
    EntityManagerFactory emf;

    private static String token;


    /** Sentencias de una petición (incluye la carga del usuario que hace el filtro JWT). Se mide la 2.ª llamada. */
    private long sentencias(String url) {
        Statistics estadisticas = emf.unwrap(SessionFactory.class).getStatistics();
        if (token == null) {
            token = rest.postForEntity("/api/v1/auth/login", Map.of("usuario", "mquispe", "clave", "clinica2026"),
                    com.fasterxml.jackson.databind.JsonNode.class).getBody().get("token").asText();
        }
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(token);
        ResponseEntity<byte[]> primera = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(cabeceras), byte[].class);
        assertThat(primera.getStatusCode()).as(url).isEqualTo(HttpStatus.OK);
        estadisticas.clear();
        rest.exchange(url, HttpMethod.GET, new HttpEntity<>(cabeceras), byte[].class);
        return estadisticas.getPrepareStatementCount();
    }

    private static LocalDate diaHabil() {
        LocalDate dia = LocalDate.now(ZoneId.of("America/Lima"));
        while (dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
            dia = dia.plusDays(1);
        }
        return dia;
    }

    /** Tope de sentencias por endpoint = lo medido hoy. Dos de ellas son siempre la carga del usuario del modo local. */
    @Test
    void ningunEndpointSuperaSuTopeDeSentencias() {
        Map<String, Integer> topes = new LinkedHashMap<>();
        topes.put("/api/v1/especialidades", 3);
        topes.put("/api/v1/profesionales/me", 3);
        topes.put("/api/v1/agenda?fecha=" + diaHabil(), 3);
        topes.put("/api/v1/agenda/semana?fecha=" + diaHabil(), 3);
        topes.put("/api/v1/agenda/resumen?fecha=" + diaHabil(), 3);
        topes.put("/api/v1/pacientes", 2);
        topes.put("/api/v1/pacientes?q=a", 3);
        topes.put("/api/v1/pacientes/" + PACIENTE, 3);
        topes.put("/api/v1/pacientes/" + PACIENTE + "/ciclos?especialidad=TO", 5);   // +1: pasos de los objetivos (lote)
        topes.put("/api/v1/pacientes/" + PACIENTE + "/vista-360", 5);   // 4 ciclos abiertos; antes 7 (una consulta por ciclo)
        topes.put("/api/v1/pacientes/" + PACIENTE + "/notas", 4);
        topes.put("/api/v1/pacientes/" + PACIENTE + "/informes-junta", 4);
        topes.put("/api/v1/pacientes/" + PACIENTE + "/informes-junta/evaluacion", 7);   // no crece con los ciclos
        topes.put("/api/v1/banco-objetivos?especialidad=TO", 4);
        topes.put("/api/v1/ciclos/" + CICLO, 4);                             // +1: pasos de los objetivos (lote)
        topes.put("/api/v1/ciclos/" + CICLO + "/sesiones", 5);              // +1: evaluaciones de pasos (lote)
        topes.put("/api/v1/ciclos/" + CICLO + "/sesiones/1", 5);            // +1: evaluaciones de pasos
        topes.put("/api/v1/ciclos/" + CICLO + "/progreso", 5);          // antes 6 (releía los objetivos)
        topes.put("/api/v1/ciclos/" + CICLO + "/reporte.pdf", 6);           // +2: pasos y evaluaciones de pasos (lote)

        StringBuilder tabla = new StringBuilder("\n===== SENTENCIAS SQL POR ENDPOINT (medidas / tope) =====\n");
        Map<String, Long> excedidos = new LinkedHashMap<>();
        topes.forEach((url, tope) -> {
            long n = sentencias(url);
            tabla.append(String.format("%4d / %-3d %s%n", n, tope, url));
            if (n > tope) {
                excedidos.put(url, n);
            }
        });
        System.out.println(tabla);
        assertThat(excedidos).as("endpoints que lanzan más sentencias que su tope (¿un N+1 nuevo?)").isEmpty();
    }
}
