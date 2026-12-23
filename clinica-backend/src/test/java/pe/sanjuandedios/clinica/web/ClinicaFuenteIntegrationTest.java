package pe.sanjuandedios.clinica.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.DigestUtils;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.sanjuandedios.clinica.BdDePrueba;
import pe.sanjuandedios.clinica.clinicadb.ClinicaDb;

/**
 * Login y agenda con la fuente de la clínica ({@code app.clinica.enabled=true}) contra el esquema real
 * {@code sch_clinica} (clinica/sch_clinica_esquema.sql) con datos sintéticos (clinica/sch_clinica_datos.sql).
 * Un mismo PostgreSQL 16 y una sola conexión: el esquema {@code sch_clinica} es la clínica (solo lectura) y
 * {@code tea_clinica} las tablas del módulo. Ver el comentario del archivo de datos
 * para las cuentas de prueba (clave de todas: clinic2026).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class ClinicaFuenteIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final String CLAVE = "clinic2026";

    @DynamicPropertySource
    static void clinica(DynamicPropertyRegistry registry) {
        registry.add("app.clinica.enabled", () -> "true");
        // Pacientes, profesionales y ciclos del módulo con los mismos códigos que la clínica (datos ficticios).
        BdDePrueba.conectar(registry, POSTGRES, BdDePrueba.MIGRACIONES_DE_DESARROLLO + ",classpath:clinica/flyway-sim");
    }

    @BeforeAll
    static void cargarClinica() throws Exception {
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            for (String archivo : new String[] {"clinica/sch_clinica_esquema.sql", "clinica/sch_clinica_datos.sql"}) {
                ScriptUtils.executeSqlScript(c, new EncodedResource(new ClassPathResource(archivo), StandardCharsets.UTF_8));
            }
        }
    }

    @Autowired
    TestRestTemplate rest;
    @Autowired
    ClinicaDb clinicaDb;
    /** Conexión de la aplicación con lectura y escritura: tablas tea_* del módulo (esquema tea_clinica). */
    @Autowired
    JdbcTemplate local;

    // ------------------------------------------------------------------ login

    @Test
    void loginConClaveMd5DevuelveJwtYDatosDelProfesional() {
        ResponseEntity<JsonNode> r = login("dhuerta", CLAVE);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody().get("token").asText()).isNotBlank();
        assertThat(r.getBody().at("/usuario/id").asText()).isEqualTo("900001");
        assertThat(r.getBody().at("/usuario/nombreUsuario").asText()).isEqualTo("dhuerta");
        assertThat(r.getBody().at("/usuario/profesionalId").asText()).isEqualTo("900001");
        assertThat(r.getBody().at("/usuario/specialtyId").asText()).isEqualTo("TO");
        assertThat(r.getBody().at("/usuario/rol").asText()).isEqualTo("TERAPEUTA");
    }

    @Test
    void laPsicologaEntraComoTerapeutaConLaEspecialidadQueLeAsignaronEnElModulo() {
        JsonNode usuario = login("rtello", CLAVE).getBody().get("usuario");

        assertThat(usuario.get("rol").asText()).isEqualTo("TERAPEUTA");
        assertThat(usuario.get("specialtyId").asText()).isEqualTo("AP");
    }

    @Test
    void elPsicologoSinEspecialidadAsignadaNoRecibeToken() {
        ResponseEntity<JsonNode> r = login("pmorales", CLAVE);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(r.getBody().get("detail").asText()).contains("Conductual o de Aprendizaje");
        assertThat(r.getBody().has("token")).isFalse();
    }

    @Test
    void neuropediatriaYAdminSonSuperusuariosSinEspecialidad() {
        JsonNode neuro = login("nrivas", CLAVE).getBody().get("usuario");
        JsonNode admin = login("procesos", CLAVE).getBody().get("usuario");

        assertThat(neuro.get("rol").asText()).isEqualTo("NEUROPEDIATRA");
        assertThat(admin.get("rol").asText()).isEqualTo("ADMIN");
        assertThat(neuro.get("specialtyId").isNull()).isTrue();
        assertThat(admin.get("profesionalId").isNull()).isTrue();
    }

    @Test
    void lasEspecialidadesSeMapeanALosIdsDelFrontend() {
        assertThat(login("hcornejo", CLAVE).getBody().at("/usuario/specialtyId").asText()).isEqualTo("TL");   // 119
        assertThat(login("dhuerta", CLAVE).getBody().at("/usuario/specialtyId").asText()).isEqualTo("TO");  // 122
        assertThat(login("rtello", CLAVE).getBody().at("/usuario/specialtyId").asText()).isEqualTo("AP");    // 96 + asignación
    }

    @Test
    void laRespuestaNuncaIncluyeElHashDeLaContrasena() {
        String md5 = DigestUtils.md5DigestAsHex(CLAVE.getBytes(StandardCharsets.UTF_8));

        ResponseEntity<String> bruta = rest.postForEntity("/api/v1/auth/login",
                Map.of("usuario", "dhuerta", "clave", CLAVE), String.class);
        JsonNode usuario = login("dhuerta", CLAVE).getBody().get("usuario");

        assertThat(bruta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(bruta.getBody()).doesNotContain(md5);
        assertThat(usuario.fieldNames()).toIterable()
                .containsExactlyInAnyOrder("id", "nombreUsuario", "rol", "profesionalId", "specialtyId");
    }

    @Test
    void claveIncorrectaResponde401() {
        ResponseEntity<JsonNode> r = login("dhuerta", "otra-clave");

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(r.getBody().get("detail").asText()).isEqualTo("Contraseña incorrecta.");
    }

    @Test
    void cuentaInexistenteResponde401UsuarioNoExiste() {
        ResponseEntity<JsonNode> r = login("no-existe", CLAVE);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(r.getBody().get("detail").asText()).isEqualTo("El usuario no existe.");
    }

    @Test
    void otraEspecialidadResponde403UsuarioNoAutorizado() {
        for (String cuenta : List.of("klanda", "sinesp", "gvaldivia")) {
            ResponseEntity<JsonNode> r = login(cuenta, CLAVE);

            assertThat(r.getStatusCode()).as(cuenta).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(r.getBody().get("detail").asText()).as(cuenta).startsWith("Usuario no autorizado");
        }
    }

    @Test
    void laCuentaSeBuscaConCoincidenciaExactaComoEnLaConsultaDeLaClinica() {
        assertThat(login("DHUERTA", CLAVE).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void sinTokenLaAgendaResponde401() {
        assertThat(rest.getForEntity("/api/v1/agenda", JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void profesionalMeSaleDelUsuarioAutenticado() {
        JsonNode me = get("/api/v1/profesionales/me", tokenDe("dhuerta")).getBody();

        assertThat(me.get("id").asText()).isEqualTo("900001");
        assertThat(me.get("fullName").asText()).isEqualTo("HUERTA LLANOS, DANIELA");
        assertThat(me.get("initials").asText()).isEqualTo("DH");
        assertThat(me.get("specialtyId").asText()).isEqualTo("TO");
        assertThat(me.get("college").asText()).as("el colegio sale de la especialidad").isEqualTo("CTMP");
        assertThat(get("/api/v1/profesionales/me", tokenDe("rtello")).getBody().get("college").asText()).isEqualTo("CPsP");
    }

    @Test
    void unApellidoMaternoNuloNoAnulaElNombre() {
        JsonNode me = get("/api/v1/profesionales/me", tokenDe("fespinoza")).getBody();

        assertThat(me.get("fullName").asText()).isEqualTo("ESPINOZA, FIORELLA");
    }

    // ------------------------------------------------------------------ agenda

    @Test
    void agendaDelDiaListaSoloLasSesionesDelProfesionalPorHora() {
        JsonNode citas = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("dhuerta")).getBody();

        // 08:00, 08:30, 09:30 y 23:30. Quedan fuera: 2026-12-02 00:00, 2026-11-30 23:30, otra especialidad (100) y otro profesional.
        assertThat(citas.findValuesAsText("time")).containsExactly("08:00:00", "08:30:00", "09:30:00", "23:30:00");
        assertThat(idsDeCitas(citas)).containsExactly("20001", "20002", "20003", "20004");
        assertThat(citas.findValuesAsText("fullName")).doesNotContain("ZAVALA NINA, THIAGO", "ORELLANA SUAREZ, SEBASTIAN");
    }

    @Test
    void laCitaTieneLaFormaDelContratoMasLosDatosDeLaClinica() {
        JsonNode primera = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("dhuerta")).getBody().get(0);

        assertThat(primera.get("id").asLong()).isEqualTo(20001L);
        assertThat(primera.get("date").asText()).isEqualTo("2026-12-01");
        assertThat(primera.get("time").asText()).isEqualTo("08:00:00");
        assertThat(primera.get("durationMinutes").asInt()).isEqualTo(30);
        assertThat(primera.get("status").asText()).isEqualTo("scheduled");
        assertThat(primera.get("specialtyId").asText()).isEqualTo("TO");
        assertThat(primera.get("specialtyName").asText()).isEqualTo("TERAPIA OCUPACIONAL");
        assertThat(primera.get("professionalName").asText()).isEqualTo("HUERTA LLANOS, DANIELA");
        assertThat(primera.at("/patient/id").asText()).isEqualTo("910001");
        assertThat(primera.at("/patient/fullName").asText()).isEqualTo("CHIRINOS LUNA, VALENTINA");
        assertThat(primera.at("/patient/initials").asText()).isEqualTo("VC");
        assertThat(primera.at("/patient/historyNumber").asText()).isEqualTo("5001");
        assertThat(primera.at("/patient/diagnoses")).isEmpty();
        // Datos de receta, orden, SEGUS y negociación de la consulta de la clínica.
        assertThat(primera.get("treatmentId").asLong()).isEqualTo(1001L);
        assertThat(primera.get("prescriptionId").asLong()).isEqualTo(8001L);
        assertThat(primera.get("orderId").asLong()).isEqualTo(9001L);
        assertThat(primera.get("procedureCode").asText()).isEqualTo("340106");
        assertThat(primera.get("procedureName").asText()).startsWith("TRATAMIENTO SIMULTÁNEO");
        assertThat(primera.get("negotiation").asText()).isEqualTo("PARTICULAR");
    }

    @Test
    void laAsistenciaDeLaClinicaSeTraduceAlEstadoDeLaCita() {
        JsonNode citas = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("dhuerta")).getBody();

        assertThat(citas.get(0).get("status").asText()).isEqualTo("scheduled"); // asistencia 0
        assertThat(citas.get(1).get("status").asText()).isEqualTo("cancelled"); // asistencia 2
        assertThat(citas.get(2).get("status").asText()).isEqualTo("attended");  // asistencia 1
    }

    @Test
    void unaSesionSinRecetaNiOrdenSigueApareciendoEnLaAgenda() {
        JsonNode sinReceta = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("dhuerta")).getBody().get(1);

        assertThat(sinReceta.get("id").asLong()).isEqualTo(20002L);
        assertThat(sinReceta.at("/patient/fullName").asText()).isEqualTo("BARRIOS, CAMILA"); // apellido materno nulo
        assertThat(sinReceta.get("prescriptionId").isNull()).isTrue();
        assertThat(sinReceta.get("orderId").isNull()).isTrue();
        assertThat(sinReceta.get("procedureCode").isNull()).isTrue();
        assertThat(sinReceta.get("negotiation").isNull()).isTrue();
    }

    @Test
    void cadaProfesionalVeSoloSuAgenda() {
        JsonNode lenguaje = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("hcornejo")).getBody();
        JsonNode psicologia = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("rtello")).getBody();

        assertThat(idsDeCitas(lenguaje)).containsExactly("20009");
        assertThat(idsDeCitas(psicologia)).containsExactly("-20011");   // de las tablas de Psicología
    }

    @Test
    void elDiaAnteriorYElSiguienteTienenSusPropiasSesiones() {
        assertThat(idsDeCitas(get("/api/v1/agenda?fecha=2026-11-30", tokenDe("dhuerta")).getBody()))
                .containsExactly("20006");
        assertThat(idsDeCitas(get("/api/v1/agenda?fecha=2026-12-02", tokenDe("dhuerta")).getBody()))
                .containsExactly("20005");
    }

    @Test
    void laSemanaTraeEnUnaConsultaLoMismoQueCadaDia() {
        JsonNode semana = get("/api/v1/agenda/semana?fecha=2026-12-01", tokenDe("dhuerta")).getBody();

        // Lunes 30-11 a domingo 06-12, por fecha y hora, con la orden de atención.
        assertThat(idsDeCitas(semana)).containsExactly("20006", "20001", "20002", "20003", "20004", "20005");
        assertThat(semana.get(1).get("orderId").asLong()).isEqualTo(9001L);
        assertThat(idsDeCitas(get("/api/v1/agenda/semana?fecha=2026-12-01", tokenDe("rtello")).getBody()))
                .containsExactly("-20011");
    }

    @Test
    void unPacienteConDatosMalosNoOcultaSuSesionNiTumbaLaSemana() {
        String token = tokenDe("rtello");
        JsonNode semana = get("/api/v1/agenda/semana?fecha=2026-12-15", token).getBody();

        // 910012: persona sin nombre ni apellidos, sin HC y sin orden. 910013: ni siquiera está en tbl_persona. 910011: completo.
        assertThat(idsDeCitas(semana)).containsExactly("-20016", "-20017", "-20018");
        assertThat(semana.findValuesAsText("fullName")).containsExactly(
                "Paciente 910012 (sin nombre)", "Paciente 910013 (sin nombre)", "VILCA RAMOS, EMILIA");
        assertThat(semana.get(0).get("orderId").isNull()).isTrue();
        assertThat(semana.get(0).at("/patient/historyNumber").isNull()).isTrue();
        for (String id : new String[] {"910012", "910013"}) {
            ResponseEntity<JsonNode> ficha = get("/api/v1/pacientes/" + id, token);
            assertThat(ficha.getStatusCode()).as(id).isEqualTo(HttpStatus.OK);
            assertThat(ficha.getBody().get("fullName").asText()).isEqualTo("Paciente " + id + " (sin nombre)");
        }
    }

    @Test
    void unPacienteQueSoloTienePsicologiaTambienSePuedeAbrir() {
        String token = tokenDe("rtello");
        JsonNode cita = get("/api/v1/agenda/semana?fecha=2026-12-08", token).getBody().get(0);

        assertThat(cita.get("id").asText()).isEqualTo("-20015");
        assertThat(cita.get("orderId").asLong()).isEqualTo(9001L);
        JsonNode paciente = get("/api/v1/pacientes/" + cita.at("/patient/id").asText(), token).getBody();
        assertThat(paciente.get("fullName").asText()).isEqualTo(cita.at("/patient/fullName").asText());
        assertThat(paciente.get("coverage").asText()).isEqualTo("PARTICULAR");
    }

    @Test
    void unDiaSinSesionesDevuelveUnaListaVacia() {
        ResponseEntity<JsonNode> r = get("/api/v1/agenda?fecha=2026-12-25", tokenDe("dhuerta"));

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r.getBody().isArray()).isTrue();
        assertThat(r.getBody()).isEmpty();
    }

    @Test
    void sinFechaLaAgendaResponde200() {
        assertThat(get("/api/v1/agenda", tokenDe("dhuerta")).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void resumenDeSemanaCuentaLasSesionesPorDiaConElMismoCriterioQueLaLista() {
        JsonNode dias = get("/api/v1/agenda/resumen?fecha=2026-12-01", tokenDe("dhuerta")).getBody();

        // Semana del lunes 30-11 al domingo 06-12: el 15-12 queda fuera.
        assertThat(dias).hasSize(3);
        assertThat(dias.get(0).get("date").asText()).isEqualTo("2026-11-30");
        assertThat(dias.get(0).get("total").asInt()).isEqualTo(1);
        assertThat(dias.get(1).get("date").asText()).isEqualTo("2026-12-01");
        assertThat(dias.get(1).get("total").asInt()).isEqualTo(4);
        assertThat(dias.get(2).get("date").asText()).isEqualTo("2026-12-02");
        assertThat(dias.get(2).get("total").asInt()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ ficha de evolución (tablas tea_*)

    @Test
    void laFichaDelPacienteDeLaAgendaSeAbreConElCodigoDeLaClinica() {
        JsonNode cita = get("/api/v1/agenda?fecha=2026-12-01", tokenDe("dhuerta")).getBody().get(0);
        String pacienteId = cita.at("/patient/id").asText();

        JsonNode paciente = get("/api/v1/pacientes/" + pacienteId, tokenDe("dhuerta")).getBody();

        assertThat(pacienteId).isEqualTo("910001");
        assertThat(paciente.get("fullName").asText()).isEqualTo("CHIRINOS LUNA, VALENTINA");
        assertThat(paciente.get("historyNumber").asText()).isEqualTo(cita.at("/patient/historyNumber").asText());
    }

    @Test
    void elCicloAbiertoDelPacienteTraeSusObjetivosYSuProgreso() {
        String token = tokenDe("dhuerta");

        JsonNode ciclo = get("/api/v1/pacientes/910001/ciclos?especialidad=TO", token).getBody();
        JsonNode progreso = get("/api/v1/ciclos/sim-cic-TO-910001/progreso", token).getBody();

        assertThat(ciclo.get("id").asText()).isEqualTo("sim-cic-TO-910001");
        assertThat(ciclo.get("status").asText()).isEqualTo("open");
        assertThat(ciclo.get("currentSession").asInt()).isEqualTo(4);
        assertThat(ciclo.get("objectives")).hasSize(2);
        assertThat(progreso.get("objectives").get(0).get("lastScore").asInt()).isEqualTo(50);
        assertThat(get("/api/v1/ciclos/sim-cic-TO-910001/sesiones", token).getBody()).hasSize(3);
    }

    @Test
    void laVista360MuestraElProgresoEnLasOtrasEspecialidades() {
        JsonNode vista = get("/api/v1/pacientes/910001/vista-360", tokenDe("dhuerta")).getBody();

        assertThat(vista).hasSize(1);
        assertThat(vista.get(0).get("specialtyId").asText()).isEqualTo("TL");
        assertThat(vista.get(0).get("professionalName").asText()).isEqualTo("Lic. Hugo Cornejo Baldeon");
    }

    @Test
    void elTerapeutaRegistraLaPrimeraSesionYSoloSeEscribeEnLasTablasDelModulo() {
        var clinica = clinicaDb.jdbc().getJdbcOperations();
        Integer sesionesClinicaAntes = clinica.queryForObject("SELECT count(*) FROM sch_clinica.tbl_tratamiento_sesion", Integer.class);

        ResponseEntity<JsonNode> creada = post("/api/v1/ciclos/sim-cic-TO-910002/sesiones", tokenDe("dhuerta"), Map.of(
                "number", 1,
                "date", "2026-12-08",
                "evaluations", Map.of("sim-obj-3", Map.of("hits", 5, "total", 10)),
                "activity", "Evaluación de línea base de la pinza.",
                "achievement", "Pinza trípode con guía parcial."));

        assertThat(creada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(creada.getBody().get("number").asInt()).isEqualTo(1);
        assertThat(creada.getBody().get("professionalName").asText()).isEqualTo("Lic. Daniela Huerta Llanos");
        assertThat(get("/api/v1/pacientes/910002/ciclos?especialidad=TO", tokenDe("dhuerta")).getBody()
                .get("currentSession").asInt()).isEqualTo(2);
        // La BD de la clínica no se tocó (además de ser de solo lectura).
        assertThat(clinica.queryForObject("SELECT count(*) FROM sch_clinica.tbl_tratamiento_sesion", Integer.class))
                .isEqualTo(sesionesClinicaAntes);
    }

    @Test
    void unTerapeutaDeOtraEspecialidadPuedeLeerPeroNoModificarElCiclo() {
        String token = tokenDe("hcornejo");

        assertThat(get("/api/v1/ciclos/sim-cic-TO-910001/sesiones", token).getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<JsonNode> intento = post("/api/v1/ciclos/sim-cic-TO-910001/sesiones", token, Map.of(
                "evaluations", Map.of("sim-obj-1", Map.of("hits", 5, "total", 10)),
                "activity", "x", "achievement", "y"));

        assertThat(intento.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ------------------------------------------------------------------ pacientes nuevos: se copian a tea_* al ver la agenda

    @Test
    void alVerLaAgendaSeCopianAlModuloElProfesionalYLosPacientesNuevos() {
        var clinica = clinicaDb.jdbc().getJdbcOperations();
        Integer personasAntes = clinica.queryForObject("SELECT count(*) FROM sch_clinica.tbl_persona", Integer.class);
        String token = tokenDe("fespinoza");

        JsonNode agenda = get("/api/v1/agenda?fecha=2026-12-03", token).getBody();

        // La agenda se devuelve completa (910006 aparece dos veces) y queda copiado lo que faltaba.
        assertThat(idsDeCitas(agenda)).containsExactly("20012", "20013", "20014");
        assertThat(pacientesGuardados("910006")).as("dos sesiones, una sola ficha").isEqualTo(1);
        assertThat(pacientesGuardados("910007")).isEqualTo(1);
        var completo = local.queryForMap("""
                SELECT nro_historia, nombres, iniciales, fecha_nac, sexo, apoderado_nombre, apoderado_relacion,
                       apoderado_telefono, cobertura, colegio
                FROM tea_paciente WHERE id = '910007'""");
        assertThat(completo).containsEntry("nro_historia", "5007")
                .containsEntry("nombres", "ROMERO CASTRO, BENJAMIN")
                .containsEntry("iniciales", "BR")
                .containsEntry("sexo", "M")
                .containsEntry("apoderado_nombre", "ROMERO NAVARRO, LUCIA")
                .containsEntry("apoderado_telefono", "900 000 004")   // celular antes que teléfono fijo
                .containsEntry("cobertura", "PARTICULAR")             // negociación de la receta del tratamiento
                .containsEntry("apoderado_relacion", null)            // el parentesco no se copia (catálogo sin confirmar)
                .containsEntry("colegio", null);
        assertThat(completo.get("fecha_nac").toString()).isEqualTo("2021-03-18");
        // 910006 llega incompleto desde la clínica: sin fecha de nacimiento, sexo desconocido, apoderado sin teléfono.
        var incompleto = local.queryForMap(
                "SELECT nro_historia, nombres, fecha_nac, sexo, apoderado_nombre, apoderado_telefono FROM tea_paciente WHERE id = '910006'");
        assertThat(incompleto).containsEntry("nro_historia", "5006").containsEntry("nombres", "BUSTAMANTE QUIROZ, ABIGAIL")
                .containsEntry("fecha_nac", null).containsEntry("sexo", null)
                .containsEntry("apoderado_nombre", "QUIROZ MEZA, CLAUDIA").containsEntry("apoderado_telefono", null);
        var profesional = local.queryForMap(
                "SELECT nombres, iniciales, especialidad_id, colegio, nro_colegiatura FROM tea_profesional WHERE id = '900007'");
        assertThat(profesional).containsEntry("nombres", "ESPINOZA, FIORELLA").containsEntry("iniciales", "FE")
                .containsEntry("especialidad_id", "TO").containsEntry("colegio", "CTMP")
                .containsEntry("nro_colegiatura", null);

        // Ver la agenda otra vez no duplica nada, y la clínica no se toca.
        get("/api/v1/agenda?fecha=2026-12-03", token);
        assertThat(pacientesGuardados("910006")).isEqualTo(1);
        assertThat(clinica.queryForObject("SELECT count(*) FROM sch_clinica.tbl_persona", Integer.class)).isEqualTo(personasAntes);
    }

    @Test
    void lasFichasCopiadasSeVenIgualQueDesdeLaClinicaYPermitenAbrirElCiclo() {
        String token = tokenDe("fespinoza");
        get("/api/v1/agenda?fecha=2026-12-03", token);

        JsonNode p = get("/api/v1/pacientes/910006", token).getBody();

        assertThat(p.get("fullName").asText()).isEqualTo("BUSTAMANTE QUIROZ, ABIGAIL");
        assertThat(p.get("historyNumber").asText()).isEqualTo("5006");
        assertThat(p.get("initials").asText()).isEqualTo("AB");
        assertThat(p.get("birthDate").isNull()).as("la clínica no informa la fecha de nacimiento").isTrue();
        assertThat(p.get("sex").isNull()).as("el código 'X' no es reconocible").isTrue();
        assertThat(p.at("/guardian/name").asText()).isEqualTo("QUIROZ MEZA, CLAUDIA");
        assertThat(p.at("/guardian/phone").isNull()).isTrue();
        assertThat(get("/api/v1/pacientes/910006/ciclos?especialidad=TO", token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(post("/api/v1/pacientes/910006/ciclos", token, Map.of("specialtyId", "TO")).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(get("/api/v1/pacientes/910006/ciclos?especialidad=TO", token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void unaAgendaSinSesionesNoCopiaNada() {
        Integer pacientesAntes = local.queryForObject("SELECT count(*) FROM tea_paciente", Integer.class);

        // dhuerta no tiene sesiones el 2026-12-03: las de fespinoza no son suyas.
        JsonNode agenda = get("/api/v1/agenda?fecha=2026-12-03", tokenDe("dhuerta")).getBody();

        assertThat(agenda).isEmpty();
        assertThat(local.queryForObject("SELECT count(*) FROM tea_paciente", Integer.class)).isEqualTo(pacientesAntes);
    }

    // ------------------------------------------------------------------ respaldo: paciente que no está en ninguna agenda

    @Test
    void unPacienteFueraDeLaAgendaSeMuestraDesdeLaClinicaSinGuardarlo() {
        JsonNode p = get("/api/v1/pacientes/910009", tokenDe("fespinoza")).getBody();

        assertThat(p.get("fullName").asText()).isEqualTo("PACHECO SOLIS, MIA");
        assertThat(p.get("historyNumber").asText()).isEqualTo("5009");
        assertThat(p.get("sex").asText()).isEqualTo("F");
        assertThat(p.get("diagnoses")).isEmpty();
        assertThat(pacientesGuardados("910009")).as("mirar no guarda nada").isZero();
    }

    @Test
    void sinFichaNoHayCiclosNiNotasNiVista360YNoSeEscribeNada() {
        String token = tokenDe("fespinoza");

        assertThat(get("/api/v1/pacientes/910009/ciclos?especialidad=TO", token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/v1/pacientes/910009/notas", token).getBody()).isEmpty();
        assertThat(get("/api/v1/pacientes/910009/vista-360", token).getBody()).isEmpty();
        assertThat(pacientesGuardados("910009")).isZero();
    }

    @Test
    void noSePuedePublicarUnaNotaAntesDeCrearLaFicha() {
        ResponseEntity<JsonNode> r = post("/api/v1/pacientes/910009/notas", tokenDe("fespinoza"), Map.of("text", "Nota de prueba"));

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(r.getBody().get("detail").asText()).contains("aún no tiene ficha");
        assertThat(pacientesGuardados("910009")).isZero();
    }

    @Test
    void siLaFichaSeRechazaNoQuedaElPacienteGuardado() {
        // hcornejo es de Terapia de Lenguaje: no puede abrir un ciclo de TO.
        ResponseEntity<JsonNode> r = post("/api/v1/pacientes/910009/ciclos", tokenDe("hcornejo"), Map.of("specialtyId", "TO"));

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(pacientesGuardados("910009")).isZero();
    }

    @Test
    void alAbrirElPrimerCicloDeUnPacienteFueraDeLaAgendaSeGuardaSuFicha() {
        String token = tokenDe("fespinoza");
        assertThat(pacientesGuardados("910008")).isZero();

        ResponseEntity<JsonNode> creado = post("/api/v1/pacientes/910008/ciclos", token, Map.of("specialtyId", "TO"));

        assertThat(creado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var paciente = local.queryForMap(
                "SELECT nro_historia, nombres, sexo, apoderado_nombre, cobertura, fecha_nac FROM tea_paciente WHERE id = '910008'");
        assertThat(paciente).containsEntry("nro_historia", "5008").containsEntry("nombres", "MEDINA ALVA, JOAQUIN")
                .containsEntry("sexo", "M").containsEntry("apoderado_nombre", null).containsEntry("cobertura", null);
        assertThat(paciente.get("fecha_nac").toString()).isEqualTo("2020-07-07");
        assertThat(local.queryForObject("SELECT count(*) FROM tea_profesional WHERE id = '900007'", Integer.class)).isEqualTo(1);
        assertThat(get("/api/v1/pacientes/910008/ciclos?especialidad=TO", token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void unPacienteFueraDelProgramaOInexistenteNoSePuedeVerNiGuardar() {
        String token = tokenDe("dhuerta");

        // 910004 existe en la clínica pero solo tiene tratamientos de otra especialidad (100).
        assertThat(get("/api/v1/pacientes/910004", token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(post("/api/v1/pacientes/910004/ciclos", token, Map.of("specialtyId", "TO")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/v1/pacientes/999999", token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/v1/pacientes/abc", token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(pacientesGuardados("910004")).isZero();
    }

    // ------------------------------------------------------------------ informe de junta

    @Test
    void elInformeDeJuntaLoRedactaNeuropediatriaYLoLeenLosTerapeutas() {
        String neuro = tokenDe("nrivas");
        String url = "/api/v1/pacientes/910003/informes-junta";
        Map<String, String> cuerpo = Map.of("date", "2026-01-15", "report", " Avance favorable. ", "indications", "TL: priorizar turnos.");

        // Solo neuropediatría redacta: ni los terapeutas ni admin.
        assertThat(post(url, tokenDe("hcornejo"), cuerpo).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(post(url, tokenDe("procesos"), cuerpo).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ResponseEntity<JsonNode> creado = post(url, neuro, cuerpo);
        assertThat(creado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(creado.getBody().get("authorName").asText()).isEqualTo("RIVAS MOLINA, NATALIA");
        assertThat(creado.getBody().get("editable").asBoolean()).isTrue();

        // Lo leen todos los terapeutas, sin poder modificarlo.
        for (String cuenta : new String[] {"hcornejo", "dhuerta", "rtello", "procesos"}) {
            JsonNode leido = get(url, tokenDe(cuenta)).getBody();
            assertThat(leido).as(cuenta).hasSize(1);
            assertThat(leido.get(0).get("report").asText()).isEqualTo("Avance favorable.");
            assertThat(leido.get(0).get("indications").asText()).isEqualTo("TL: priorizar turnos.");
            assertThat(leido.get(0).get("editable").asBoolean()).isFalse();
        }

        // El autor lo corrige; queda auditado y no se duplica.
        String id = creado.getBody().get("id").asText();
        assertThat(put(url + "/" + id, tokenDe("hcornejo"), Map.of("report", "x")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ResponseEntity<JsonNode> corregido = put(url + "/" + id, neuro, Map.of("report", "Avance muy favorable."));
        assertThat(corregido.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(corregido.getBody().get("date").asText()).as("sin fecha se conserva la de la junta").isEqualTo("2026-01-15");
        assertThat(corregido.getBody().get("indications").isNull()).isTrue();
        assertThat(corregido.getBody().get("updatedAt").isNull()).isFalse();
        assertThat(get(url, neuro).getBody()).hasSize(1);
        assertThat(local.queryForMap("SELECT creado_usuario, modificado_usuario FROM tea_informe_junta WHERE id = ?", id))
                .containsEntry("creado_usuario", "nrivas").containsEntry("modificado_usuario", "nrivas");

        // Otro neuropediatra puede leerlo, pero no corregir lo que no escribió.
        local.update("UPDATE tea_informe_junta SET creado_usuario = 'otro' WHERE id = ?", id);
        assertThat(put(url + "/" + id, neuro, Map.of("report", "x")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        // El informe es de ese paciente: no se alcanza desde otro.
        assertThat(put("/api/v1/pacientes/910001/informes-junta/" + id, neuro, Map.of("report", "x")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void elInformeDeJuntaExigeTextoYUnaFechaNoFutura() {
        String url = "/api/v1/pacientes/910002/informes-junta";
        String neuro = tokenDe("nrivas");

        assertThat(post(url, neuro, Map.of("report", "  ")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post(url, neuro, Map.of("report", "x", "date", "2999-01-01")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(get(url, neuro).getBody()).isEmpty();
    }

    @Test
    void elInformeDeJuntaCreaLaFichaDelPacienteSiAunNoLaTiene() {
        String url = "/api/v1/pacientes/910011/informes-junta";
        assertThat(post(url, tokenDe("nrivas"), Map.of("report", "Primera junta.")).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(pacientesGuardados("910011")).isEqualTo(1);
        assertThat(get(url, tokenDe("rtello")).getBody()).hasSize(1);
    }

    @Test
    void laEvaluacionDeLaJuntaMuestraTodasLasTerapiasComoEstabanEnEsaFecha() {
        String url = "/api/v1/pacientes/910001/informes-junta/evaluacion";
        String primera = local.queryForObject(
                "SELECT min(fecha)::text FROM tea_sesion WHERE ciclo_id = 'sim-cic-TO-910001'", String.class);
        long total = local.queryForObject(
                "SELECT count(*) FROM tea_sesion WHERE ciclo_id = 'sim-cic-TO-910001'", Long.class);

        // Todos ven todas las terapias, incluida la propia.
        for (String cuenta : new String[] {"nrivas", "dhuerta", "procesos"}) {
            JsonNode hoy = get(url, tokenDe(cuenta)).getBody();
            assertThat(hoy.findValuesAsText("specialtyId")).as(cuenta).contains("TO", "TL");
            JsonNode to = terapia(hoy, "TO");
            assertThat(to.get("sessions")).hasSize((int) total);
            assertThat(to.get("cycle").get("objectives")).isNotEmpty();
        }

        // A la fecha de la primera sesión solo existía esa.
        JsonNode antes = terapia(get(url + "?fecha=" + primera, tokenDe("nrivas")).getBody(), "TO");
        assertThat(antes.get("sessions")).hasSize(1);
        assertThat(antes.get("cycle").get("currentSession").asInt()).isEqualTo(2);
        assertThat(antes.get("cycle").get("status").asText()).isEqualTo("open");

        assertThat(get(url + "?fecha=2000-01-01", tokenDe("nrivas")).getBody()).isEmpty();
        assertThat(get("/api/v1/pacientes/999999999/informes-junta/evaluacion", tokenDe("nrivas")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void laEvaluacionDeLaJuntaConservaLosCiclosCerradosYLosObjetivosRetiradosDespues() {
        String url = "/api/v1/pacientes/910005/informes-junta/evaluacion";
        String ciclo = "sim-cic-AP-910005";
        String hoy = local.queryForObject("SELECT current_date::text", String.class);
        String ayer = local.queryForObject("SELECT (current_date - 1)::text", String.class);
        int objetivos = terapia(get(url, tokenDe("nrivas")).getBody(), "AP").get("cycle").get("objectives").size();
        try {
            local.update("UPDATE tea_ciclo SET estado = 'CERRADO', fecha_cierre = ?::date WHERE id = ?", hoy, ciclo);
            local.update("UPDATE tea_objetivo_ciclo SET activo = false, retirado_en = now() WHERE ciclo_id = ?", ciclo);

            JsonNode cerrado = terapia(get(url + "?fecha=" + hoy, tokenDe("nrivas")).getBody(), "AP").get("cycle");
            assertThat(cerrado.get("status").asText()).isEqualTo("closed");
            assertThat(cerrado.get("objectives")).isEmpty();

            JsonNode abierto = terapia(get(url + "?fecha=" + ayer, tokenDe("nrivas")).getBody(), "AP").get("cycle");
            assertThat(abierto.get("status").asText()).isEqualTo("open");
            assertThat(abierto.get("closedAt").isNull()).isTrue();
            assertThat(abierto.get("objectives")).hasSize(objetivos);
        } finally {
            local.update("UPDATE tea_objetivo_ciclo SET activo = true, retirado_en = NULL WHERE ciclo_id = ?", ciclo);
            local.update("UPDATE tea_ciclo SET estado = 'ABIERTO', fecha_cierre = NULL WHERE id = ?", ciclo);
        }
    }

    private static JsonNode terapia(JsonNode evaluacion, String especialidad) {
        for (JsonNode t : evaluacion) {
            if (especialidad.equals(t.get("specialtyId").asText())) {
                return t;
            }
        }
        throw new AssertionError("Falta la terapia " + especialidad + " en " + evaluacion);
    }

    // ------------------------------------------------------------------ solo lectura

    @Test
    void laConexionDeLaClinicaRechazaCualquierEscritura() {
        var jdbc = clinicaDb.jdbc().getJdbcOperations();
        Integer antes = jdbc.queryForObject("SELECT count(*) FROM sch_clinica.tbl_usuario", Integer.class);

        assertThat(jdbc.queryForObject("SHOW transaction_read_only", String.class)).isEqualTo("on");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM sch_clinica.tbl_usuario"))
                .hasMessageContaining("read-only");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO sch_clinica.tbl_persona (persona_cod, persona_nmb1) VALUES (999999, 'X')"))
                .hasMessageContaining("read-only");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM sch_clinica.tbl_usuario", Integer.class)).isEqualTo(antes);
    }

    @Test
    void lasConexionesQueLeenLaClinicaVuelvenAlPoolListasParaEscribir() {
        var clinica = clinicaDb.jdbc().getJdbcOperations();

        // Más iteraciones que conexiones tiene el pool (10): cada conexión se usa primero para leer la clínica y luego
        // para escribir en el módulo; si una volviera "contaminada" de solo lectura, el UPDATE fallaría.
        for (int i = 0; i < 30; i++) {
            assertThat(clinica.queryForObject("SELECT count(*) FROM sch_clinica.tbl_usuario", Integer.class)).isPositive();
            assertThat(local.update("UPDATE tea_especialidad SET color = color")).isEqualTo(4);
            assertThat(local.queryForObject("SHOW transaction_read_only", String.class)).isEqualTo("off");
        }
    }

    @Test
    void lasTablasDelModuloEstanEnTeaClinicaYLasDeLaClinicaEnSchClinica() {
        assertThat(local.queryForObject("SHOW search_path", String.class)).isEqualTo(BdDePrueba.ESQUEMA_DEL_MODULO);
        assertThat(local.queryForObject(
                "SELECT table_schema FROM information_schema.tables WHERE table_name = 'tea_paciente'", String.class))
                .isEqualTo("tea_clinica");
        assertThat(local.queryForObject(
                "SELECT table_schema FROM information_schema.tables WHERE table_name = 'tbl_usuario'", String.class))
                .isEqualTo("sch_clinica");
    }

    // ------------------------------------------------------------------ utilidades

    private ResponseEntity<JsonNode> login(String usuario, String clave) {
        return rest.postForEntity("/api/v1/auth/login", Map.of("usuario", usuario, "clave", clave), JsonNode.class);
    }

    private String tokenDe(String usuario) {
        return login(usuario, CLAVE).getBody().get("token").asText();
    }

    /** Filas de {@code tea_paciente} con ese id (la ficha del módulo, no el paciente de la clínica). */
    private int pacientesGuardados(String id) {
        return local.queryForObject("SELECT count(*) FROM tea_paciente WHERE id = ?", Integer.class, id);
    }

    /** Ids de las citas (solo el nivel superior: los pacientes anidados también tienen un campo "id"). */
    private static java.util.List<String> idsDeCitas(JsonNode citas) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        citas.forEach(c -> ids.add(c.get("id").asText()));
        return ids;
    }

    private ResponseEntity<JsonNode> post(String url, String token, Object cuerpo) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(token);
        return rest.exchange(url, HttpMethod.POST, new HttpEntity<>(cuerpo, cabeceras), JsonNode.class);
    }

    private ResponseEntity<JsonNode> put(String url, String token, Object cuerpo) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(token);
        return rest.exchange(url, HttpMethod.PUT, new HttpEntity<>(cuerpo, cabeceras), JsonNode.class);
    }

    private ResponseEntity<JsonNode> get(String url, String token) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBearerAuth(token);
        return rest.exchange(url, HttpMethod.GET, new HttpEntity<>(cabeceras), JsonNode.class);
    }
}
