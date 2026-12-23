package pe.sanjuandedios.clinica.clinicadb;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

/**
 * Agenda de sesiones de un profesional. Solo SELECT sobre {@code sch_clinica}. La clínica guarda las sesiones en dos juegos
 * de tablas, que aquí se unen:
 * <ul>
 *   <li>Psicología: {@code tbl_psicologia_serv_sesion} y {@code tbl_psicologia_serv}; el profesional es
 *       {@code psicologia_serv_sesion_pacod}. No tiene receta y su id de sesión se devuelve en negativo para que no choque
 *       con el de la otra tabla.</li>
 *   <li>Las demás terapias: {@code tbl_tratamiento_sesion} y {@code tbl_tratamiento}; el profesional es
 *       {@code tratamiento_pacod}.</li>
 * </ul>
 * La fecha se filtra como rango {@code [desde, hasta)}; todo lo que acompaña a la sesión (persona, HC, orden, SEGUS,
 * negociación) va con {@code LEFT JOIN} para que un dato faltante no la haga desaparecer; los códigos salen de la propia
 * sesión y los nombres se arman en Java ({@link NombresPersona}), sin que un NULL los anule. Sin profesional (superusuarios) se ven las
 * sesiones de todo el centro.
 */
@Repository
@ClinicaHabilitada
@RequiredArgsConstructor
public class ClinicaAgendaRepository {

    /** Máximo de sesiones que devuelve la búsqueda por paciente. */
    private static final int MAX_BUSQUEDA = 300;

    private static final String TRATAMIENTO_SESIONES = """
            SELECT ts.tratamiento_sesion_cod          AS sesion_cod,
                   ts.tratamiento_sesion_fprogramada  AS fprogramada,
                   ts.tratamiento_sesion_duracion     AS duracion,
                   ts.tratamiento_sesion_asistencia   AS asistencia,
                   t.tratamiento_cod                  AS tratamiento_cod,
                   rm.recetamed_cod                   AS receta_cod,
                   oa.ordatencion_cod                 AS orden_cod,
                   t.tratamiento_paciente_cod         AS paciente_cod,
                   p.persona_apep                     AS pac_apep,
                   p.persona_apem                     AS pac_apem,
                   p.persona_nmb1                     AS pac_nmb1,
                   pac.paciente_hstclinica_cod        AS hc,
                   sd.segus_det_identificador         AS segus_cod,
                   sd.segus_det_dsc                   AS segus_dsc,
                   t.tratamiento_pacod                AS prof_cod,
                   prof.persona_apep                  AS prof_apep,
                   prof.persona_apem                  AS prof_apem,
                   prof.persona_nmb1                  AS prof_nmb1,
                   t.tratamiento_emcod                AS esp_cod,
                   esp.espprofatencion_dsc            AS esp_dsc,
                   np.negociacionprecio_dsc           AS negociacion
            FROM sch_clinica.tbl_tratamiento_sesion ts
            INNER JOIN sch_clinica.tbl_tratamiento t ON t.tratamiento_cod = ts.tratamiento_sesion_tcod
            LEFT JOIN sch_clinica.tbl_persona p ON p.persona_cod = t.tratamiento_paciente_cod
            LEFT JOIN sch_clinica.tbl_persona prof ON prof.persona_cod = t.tratamiento_pacod
            LEFT JOIN sch_clinica.tbl_espprofatencion esp ON esp.espprofatencion_cod = t.tratamiento_emcod
            LEFT JOIN sch_clinica.tbl_paciente pac ON pac.paciente_cod = t.tratamiento_paciente_cod
            LEFT JOIN sch_clinica.tbl_recetamedsegus rms ON rms.recetamedsegus_cod = t.tratamiento_rmseguscod
            LEFT JOIN sch_clinica.tbl_recetamed rm ON rm.recetamed_cod = rms.recetamedsegus_rmcod
            LEFT JOIN sch_clinica.tbl_ordatencion oa ON oa.ordatencion_cod = rm.recetamed_ordatenciondet_cod
            LEFT JOIN sch_clinica.tbl_segus_det sd ON sd.segus_det_cod = rms.recetamedsegus_segusdet_cod
            LEFT JOIN sch_clinica.tbl_negociacionprecio np ON np.negociacionprecio_cod = oa.ordatencion_negprc_emp_aseg_ncod
            WHERE t.tratamiento_emcod IN (:especialidades)
              AND t.tratamiento_emcod <> :psicologia
              AND ts.tratamiento_sesion_fprogramada >= :desde
              AND ts.tratamiento_sesion_fprogramada <  :hasta
            """;

    private static final String PSICOLOGIA_SESIONES = """
            SELECT -pss.psicologia_serv_sesion_cod          AS sesion_cod,
                   pss.psicologia_serv_sesion_fprogramada   AS fprogramada,
                   pss.psicologia_serv_sesion_duracion      AS duracion,
                   pss.psicologia_serv_sesion_asistencia    AS asistencia,
                   ps.psicologia_serv_cod                   AS tratamiento_cod,
                   CAST(NULL AS integer)                    AS receta_cod,
                   oa.ordatencion_cod                       AS orden_cod,
                   ps.psicologia_serv_paciente_cod          AS paciente_cod,
                   p.persona_apep                           AS pac_apep,
                   p.persona_apem                           AS pac_apem,
                   p.persona_nmb1                           AS pac_nmb1,
                   pac.paciente_hstclinica_cod              AS hc,
                   sd.segus_det_identificador               AS segus_cod,
                   sd.segus_det_dsc                         AS segus_dsc,
                   pss.psicologia_serv_sesion_pacod         AS prof_cod,
                   prof.persona_apep                        AS prof_apep,
                   prof.persona_apem                        AS prof_apem,
                   prof.persona_nmb1                        AS prof_nmb1,
                   pss.psicologia_serv_sesion_emcod         AS esp_cod,
                   esp.espprofatencion_dsc                  AS esp_dsc,
                   np.negociacionprecio_dsc                 AS negociacion
            FROM sch_clinica.tbl_psicologia_serv_sesion pss
            INNER JOIN sch_clinica.tbl_psicologia_serv ps ON ps.psicologia_serv_cod = pss.psicologia_serv_sesion_pscod
            LEFT JOIN sch_clinica.tbl_persona p ON p.persona_cod = ps.psicologia_serv_paciente_cod
            LEFT JOIN sch_clinica.tbl_persona prof ON prof.persona_cod = pss.psicologia_serv_sesion_pacod
            LEFT JOIN sch_clinica.tbl_espprofatencion esp ON esp.espprofatencion_cod = pss.psicologia_serv_sesion_emcod
            LEFT JOIN sch_clinica.tbl_paciente pac ON pac.paciente_cod = ps.psicologia_serv_paciente_cod
            LEFT JOIN sch_clinica.tbl_ordatencion oa ON oa.ordatencion_cod = ps.psicologia_serv_oacod
            LEFT JOIN sch_clinica.tbl_segus_det sd ON sd.segus_det_tdcod = ps.psicologia_serv_tarifariocod
                                                  AND sd.segus_det_tditem = ps.psicologia_serv_tarifarioitem
            LEFT JOIN sch_clinica.tbl_negociacionprecio np ON np.negociacionprecio_cod = oa.ordatencion_negprc_emp_aseg_ncod
            WHERE pss.psicologia_serv_sesion_emcod IN (:especialidades)
              AND pss.psicologia_serv_sesion_emcod = :psicologia
              AND pss.psicologia_serv_sesion_fprogramada >= :desde
              AND pss.psicologia_serv_sesion_fprogramada <  :hasta
            """;

    /** Solo las sesiones del profesional, en cada juego de tablas. */
    private static final String DEL_TRATANTE = "  AND t.tratamiento_pacod = :percod\n";
    private static final String DEL_PSICOLOGO = "  AND pss.psicologia_serv_sesion_pacod = :percod\n";

    private static final String ORDEN = "ORDER BY fprogramada, sesion_cod\n";

    private final ClinicaDb db;
    private final ClinicaProperties props;

    /** Sesiones programadas el {@code dia}, por hora: las del profesional o, con {@code null}, las de todo el centro. */
    public List<SesionAgenda> sesionesDelDia(Integer personaCod, LocalDate dia) {
        return sesionesEntre(personaCod, dia, dia);
    }

    /** Lo mismo entre dos días (ambos incluidos), en una sola consulta: la pantalla de agenda pide la semana entera. */
    public List<SesionAgenda> sesionesEntre(Integer personaCod, LocalDate desde, LocalDate hastaInclusive) {
        return db.jdbc().query(sesiones(personaCod, "") + ORDEN,
                parametros(personaCod, desde, hastaInclusive.plusDays(1)), (rs, n) -> mapear(rs));
    }

    /** Cantidad de sesiones por día, para marcar el calendario (solo días con sesiones). */
    public List<DiaConteo> contarPorDia(Integer personaCod, LocalDate desde, LocalDate hastaInclusive) {
        String sql = "SELECT CAST(s.fprogramada AS date) AS dia, count(*) AS total FROM (" + sesiones(personaCod, "")
                + ") s GROUP BY CAST(s.fprogramada AS date) ORDER BY 1";
        return db.jdbc().query(sql,
                parametros(personaCod, desde, hastaInclusive.plusDays(1)),
                (rs, n) -> new DiaConteo(rs.getObject("dia", LocalDate.class), rs.getLong("total")));
    }

    /**
     * Sesiones entre {@code desde} y {@code hasta} de los pacientes cuyo nombre contiene todas las palabras del texto
     * (en cualquier orden) o cuya historia clínica es el texto. Máximo {@value #MAX_BUSQUEDA}, por fecha.
     */
    public List<SesionAgenda> buscarPorPaciente(Integer personaCod, String texto, LocalDate desde,
                                                LocalDate hastaInclusive) {
        MapSqlParameterSource params = parametros(personaCod, desde, hastaInclusive.plusDays(1));
        String[] palabras = texto.trim().toUpperCase().split("\\s+");
        StringBuilder porNombre = new StringBuilder();
        for (int i = 0; i < palabras.length; i++) {
            porNombre.append(i == 0 ? "" : " AND ").append("upper(coalesce(p.persona_apep, '') || ' ' || ")
                    .append("coalesce(p.persona_apem, '') || ' ' || coalesce(p.persona_nmb1, '')) LIKE :palabra").append(i);
            params.addValue("palabra" + i, "%" + palabras[i].replace("%", "").replace("_", "") + "%");
        }
        params.addValue("historia", texto.trim());
        String filtro = "  AND ((" + porNombre + ") OR CAST(pac.paciente_hstclinica_cod AS varchar) = :historia)\n";
        return db.jdbc().query(sesiones(personaCod, filtro) + ORDEN + "LIMIT " + MAX_BUSQUEDA,
                params, (rs, n) -> mapear(rs));
    }

    /** Las sesiones de los dos juegos de tablas, con el mismo filtro adicional sobre el paciente. */
    private static String sesiones(Integer personaCod, String filtro) {
        boolean todas = personaCod == null;
        return TRATAMIENTO_SESIONES + (todas ? "" : DEL_TRATANTE) + filtro
                + "UNION ALL\n"
                + PSICOLOGIA_SESIONES + (todas ? "" : DEL_PSICOLOGO) + filtro;
    }

    private MapSqlParameterSource parametros(Integer personaCod, LocalDate desde, LocalDate hastaExclusive) {
        return new MapSqlParameterSource()
                .addValue("percod", personaCod)
                .addValue("especialidades", props.especialidades())
                .addValue("psicologia", EspecialidadClinica.PSICOLOGIA.codigo())
                .addValue("desde", desde.atStartOfDay())
                .addValue("hasta", hastaExclusive.atStartOfDay());
    }

    private static SesionAgenda mapear(ResultSet rs) throws SQLException {
        return new SesionAgenda(
                rs.getInt("sesion_cod"),
                rs.getObject("fprogramada", LocalDateTime.class),
                entero(rs, "duracion"),
                entero(rs, "asistencia"),
                rs.getInt("tratamiento_cod"),
                entero(rs, "receta_cod"),
                entero(rs, "orden_cod"),
                rs.getInt("paciente_cod"),
                NombresPersona.dePaciente(rs.getInt("paciente_cod"), rs.getString("pac_apep"), rs.getString("pac_apem"),
                        rs.getString("pac_nmb1")),
                NombresPersona.iniciales(rs.getString("pac_apep"), rs.getString("pac_nmb1")),
                entero(rs, "hc"),
                rs.getString("segus_cod"),
                rs.getString("segus_dsc"),
                rs.getInt("prof_cod"),
                NombresPersona.completo(rs.getString("prof_apep"), rs.getString("prof_apem"), rs.getString("prof_nmb1")),
                rs.getInt("esp_cod"),
                rs.getString("esp_dsc"),
                rs.getString("negociacion"));
    }

    private static Integer entero(ResultSet rs, String columna) throws SQLException {
        int valor = rs.getInt(columna);
        return rs.wasNull() ? null : valor;
    }

    /** Cantidad de sesiones de un día. */
    public record DiaConteo(LocalDate dia, long total) {}
}
