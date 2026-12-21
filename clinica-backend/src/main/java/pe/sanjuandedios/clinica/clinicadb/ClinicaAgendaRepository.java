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
 * Agenda de sesiones de un profesional. Solo SELECT sobre {@code sch_clinica}. Mismas tablas y uniones que la
 * consulta del documento fuente, con estos cambios deliberados:
 * <ul>
 *   <li>fecha como rango {@code [desde, hasta)} en vez de {@code DATE(col) = :fecha}, con parámetros tipados (sin el
 *       problema del formato DD-MM-YYYY) y sin envolver la columna en una función;</li>
 *   <li>receta, orden, SEGUS, negociación y HC pasan a {@code LEFT JOIN}: un dato faltante ya no hace desaparecer la sesión
 *       (con INNER JOIN se perdía 1 de 421 sesiones del día medido);</li>
 *   <li>nombres armados en Java (un apellido nulo no anula el nombre) y {@code ORDER BY} por hora.</li>
 * </ul>
 * El profesional se filtra por {@code tratamiento_pacod}, que es {@code prof.persona_cod} de la consulta original. Sin
 * profesional (superusuarios) se ven las sesiones de todo el centro.
 */
@Repository
@ClinicaHabilitada
@RequiredArgsConstructor
public class ClinicaAgendaRepository {

    private static final String FROM_BASICO = """
            FROM sch_clinica.tbl_tratamiento_sesion ts
            INNER JOIN sch_clinica.tbl_tratamiento t ON t.tratamiento_cod = ts.tratamiento_sesion_tcod
            INNER JOIN sch_clinica.tbl_persona p ON p.persona_cod = t.tratamiento_paciente_cod
            INNER JOIN sch_clinica.tbl_persona prof ON prof.persona_cod = t.tratamiento_pacod
            INNER JOIN sch_clinica.tbl_espprofatencion esp ON esp.espprofatencion_cod = t.tratamiento_emcod
            """;

    private static final String FILTRO = """
            WHERE t.tratamiento_emcod IN (:especialidades)
              AND ts.tratamiento_sesion_fprogramada >= :desde
              AND ts.tratamiento_sesion_fprogramada <  :hasta
            """;

    /** Solo las sesiones del profesional. */
    private static final String DEL_PROFESIONAL = "  AND t.tratamiento_pacod = :percod\n";

    /** Máximo de sesiones que devuelve la búsqueda por paciente. */
    private static final int MAX_BUSQUEDA = 300;

    private static final String SQL_SESIONES = """
            SELECT ts.tratamiento_sesion_cod          AS sesion_cod,
                   ts.tratamiento_sesion_fprogramada  AS fprogramada,
                   ts.tratamiento_sesion_duracion     AS duracion,
                   ts.tratamiento_sesion_asistencia   AS asistencia,
                   t.tratamiento_cod                  AS tratamiento_cod,
                   rm.recetamed_cod                   AS receta_cod,
                   oa.ordatencion_cod                 AS orden_cod,
                   p.persona_cod                      AS paciente_cod,
                   p.persona_apep                     AS pac_apep,
                   p.persona_apem                     AS pac_apem,
                   p.persona_nmb1                     AS pac_nmb1,
                   pac.paciente_hstclinica_cod        AS hc,
                   sd.segus_det_identificador         AS segus_cod,
                   sd.segus_det_dsc                   AS segus_dsc,
                   prof.persona_cod                   AS prof_cod,
                   prof.persona_apep                  AS prof_apep,
                   prof.persona_apem                  AS prof_apem,
                   prof.persona_nmb1                  AS prof_nmb1,
                   esp.espprofatencion_cod            AS esp_cod,
                   esp.espprofatencion_dsc            AS esp_dsc,
                   np.negociacionprecio_dsc           AS negociacion
            """ + FROM_BASICO + """
            LEFT JOIN sch_clinica.tbl_paciente pac ON pac.paciente_cod = p.persona_cod
            LEFT JOIN sch_clinica.tbl_recetamedsegus rms ON rms.recetamedsegus_cod = t.tratamiento_rmseguscod
            LEFT JOIN sch_clinica.tbl_recetamed rm ON rm.recetamed_cod = rms.recetamedsegus_rmcod
            LEFT JOIN sch_clinica.tbl_ordatencion oa ON oa.ordatencion_cod = rm.recetamed_ordatenciondet_cod
            LEFT JOIN sch_clinica.tbl_segus_det sd ON sd.segus_det_cod = rms.recetamedsegus_segusdet_cod
            LEFT JOIN sch_clinica.tbl_negociacionprecio np ON np.negociacionprecio_cod = oa.ordatencion_negprc_emp_aseg_ncod
            """ + FILTRO;

    private static final String ORDEN = "ORDER BY ts.tratamiento_sesion_fprogramada, ts.tratamiento_sesion_cod\n";

    private static final String SQL_CONTEO_POR_DIA = """
            SELECT CAST(ts.tratamiento_sesion_fprogramada AS date) AS dia, count(*) AS total
            """ + FROM_BASICO + FILTRO;

    private static final String AGRUPADO_POR_DIA = """
            GROUP BY CAST(ts.tratamiento_sesion_fprogramada AS date)
            ORDER BY 1
            """;

    private final ClinicaDb db;
    private final ClinicaProperties props;

    /** Sesiones programadas el {@code dia}, por hora: las del profesional o, con {@code null}, las de todo el centro. */
    public List<SesionAgenda> sesionesDelDia(Integer personaCod, LocalDate dia) {
        return db.jdbc().query(SQL_SESIONES + delProfesional(personaCod) + ORDEN,
                parametros(personaCod, dia, dia.plusDays(1)), (rs, n) -> mapear(rs));
    }

    /** Cantidad de sesiones por día, para marcar el calendario (solo días con sesiones). */
    public List<DiaConteo> contarPorDia(Integer personaCod, LocalDate desde, LocalDate hastaInclusive) {
        return db.jdbc().query(SQL_CONTEO_POR_DIA + delProfesional(personaCod) + AGRUPADO_POR_DIA,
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
        return db.jdbc().query(SQL_SESIONES + delProfesional(personaCod) + filtro + ORDEN + "LIMIT " + MAX_BUSQUEDA,
                params, (rs, n) -> mapear(rs));
    }

    private static String delProfesional(Integer personaCod) {
        return personaCod == null ? "" : DEL_PROFESIONAL;
    }

    private MapSqlParameterSource parametros(Integer personaCod, LocalDate desde, LocalDate hastaExclusive) {
        return new MapSqlParameterSource()
                .addValue("percod", personaCod)
                .addValue("especialidades", props.especialidades())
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
                NombresPersona.completo(rs.getString("pac_apep"), rs.getString("pac_apem"), rs.getString("pac_nmb1")),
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
