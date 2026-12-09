package pe.sanjuandedios.clinica.clinicadb;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

/**
 * Usuarios de la clínica para el login. Solo SELECT sobre {@code sch_clinica}. Mismas tablas y uniones que
 * "CONSULTA DE USUARIO TEA" del documento fuente; la contraseña no se compara en SQL (se verifica en la app).
 */
@Repository
@ClinicaHabilitada
@RequiredArgsConstructor
@Slf4j
public class ClinicaUsuarioRepository {

    private static final String SQL_BASE = """
            SELECT usu.usuario_persona_cod AS persona_cod,
                   usu.usuario_cuenta      AS cuenta,
                   usu.usuario_pass        AS clave_md5,
                   per.persona_apep        AS apep,
                   per.persona_apem        AS apem,
                   per.persona_nmb1        AS nmb1,
                   esp.espprofatencion_cod AS esp_cod,
                   esp.espprofatencion_dsc AS esp_dsc
            FROM sch_clinica.tbl_usuario usu
            INNER JOIN sch_clinica.tbl_persona per ON per.persona_cod = usu.usuario_persona_cod
            INNER JOIN sch_clinica.tbl_profatencion_espmedica espp ON espp.profatencion_espmedica_pacod = per.persona_cod
            INNER JOIN sch_clinica.tbl_espprofatencion esp ON esp.espprofatencion_cod = espp.profatencion_espmedica_emcod
            WHERE usu.usuario_cuenta = :cuenta
              AND esp.espprofatencion_cod IN (:especialidades)
            """;

    /** Filtro opcional (ver {@code app.clinica.exigir-activo}); el significado de estos valores aún no está confirmado. */
    private static final String FILTRO_ACTIVO = """
              AND usu.usuario_estado = 1
              AND espp.profatencion_espmedica_habilitado = 1
            """;

    private static final String ORDEN = " ORDER BY esp.espprofatencion_cod";

    private final ClinicaDb db;
    private final ClinicaProperties props;

    /** Usuario de la cuenta (coincidencia exacta, como en la consulta original) con su especialidad. */
    public Optional<ClinicaUsuario> buscarPorCuenta(String cuenta) {
        if (cuenta == null || cuenta.isBlank() || props.especialidades().isEmpty()) {
            return Optional.empty();
        }
        String sql = SQL_BASE + (props.exigirActivo() ? FILTRO_ACTIVO : "") + ORDEN;
        var params = new MapSqlParameterSource()
                .addValue("cuenta", cuenta)
                .addValue("especialidades", props.especialidades());
        List<ClinicaUsuario> filas = db.jdbc().query(sql, params, (rs, n) -> new ClinicaUsuario(
                rs.getInt("persona_cod"),
                rs.getString("cuenta"),
                rs.getString("clave_md5"),
                NombresPersona.completo(rs.getString("apep"), rs.getString("apem"), rs.getString("nmb1")),
                NombresPersona.iniciales(rs.getString("apep"), rs.getString("nmb1")),
                rs.getInt("esp_cod"),
                rs.getString("esp_dsc")));
        if (filas.size() > 1) {
            log.warn("La cuenta '{}' tiene {} especialidades; se usa la de menor código ({}).",
                    cuenta, filas.size(), filas.get(0).especialidadCod());
        }
        return filas.stream().findFirst();
    }
}
