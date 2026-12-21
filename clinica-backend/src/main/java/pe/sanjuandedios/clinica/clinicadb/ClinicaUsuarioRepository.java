package pe.sanjuandedios.clinica.clinicadb;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

/**
 * Cuentas de la clínica para el login. Solo SELECT sobre {@code sch_clinica}. Trae la cuenta con todas sus
 * especialidades (o ninguna), para que el login distinga "el usuario no existe" de "el usuario no está autorizado".
 * La contraseña no se compara en SQL (se verifica en la app).
 */
@Repository
@ClinicaHabilitada
@RequiredArgsConstructor
public class ClinicaUsuarioRepository {

    private static final String SQL = """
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
            LEFT JOIN sch_clinica.tbl_profatencion_espmedica espp ON espp.profatencion_espmedica_pacod = per.persona_cod
            %s
            LEFT JOIN sch_clinica.tbl_espprofatencion esp ON esp.espprofatencion_cod = espp.profatencion_espmedica_emcod
            WHERE usu.usuario_cuenta = :cuenta
            %s
            ORDER BY esp.espprofatencion_cod
            """;

    /** Filtro opcional (ver {@code app.clinica.exigir-activo}); el significado de estos valores aún no está confirmado. */
    private static final String ESPECIALIDAD_HABILITADA = "AND espp.profatencion_espmedica_habilitado = 1";
    private static final String USUARIO_ACTIVO = "AND usu.usuario_estado = 1";

    private final ClinicaDb db;
    private final ClinicaProperties props;

    /** Cuenta (coincidencia exacta, como en la consulta original) con sus especialidades; vacío si no existe. */
    public Optional<ClinicaUsuario> buscarPorCuenta(String cuenta) {
        if (cuenta == null || cuenta.isBlank()) {
            return Optional.empty();
        }
        String sql = SQL.formatted(props.exigirActivo() ? ESPECIALIDAD_HABILITADA : "",
                props.exigirActivo() ? USUARIO_ACTIVO : "");
        var params = new MapSqlParameterSource().addValue("cuenta", cuenta);
        List<Fila> filas = db.jdbc().query(sql, params, (rs, n) -> {
            int esp = rs.getInt("esp_cod");
            return new Fila(
                    rs.getInt("persona_cod"),
                    rs.getString("cuenta"),
                    rs.getString("clave_md5"),
                    NombresPersona.completo(rs.getString("apep"), rs.getString("apem"), rs.getString("nmb1")),
                    NombresPersona.iniciales(rs.getString("apep"), rs.getString("nmb1")),
                    rs.wasNull() ? null : new ClinicaUsuario.Especialidad(esp, rs.getString("esp_dsc")));
        });
        if (filas.isEmpty()) {
            return Optional.empty();
        }
        Fila f = filas.get(0);
        List<ClinicaUsuario.Especialidad> especialidades = filas.stream()
                .map(Fila::especialidad).filter(Objects::nonNull).distinct().toList();
        return Optional.of(new ClinicaUsuario(f.personaCod(), f.cuenta(), f.claveMd5(), f.nombre(), f.iniciales(),
                especialidades));
    }

    private record Fila(int personaCod, String cuenta, String claveMd5, String nombre, String iniciales,
                        ClinicaUsuario.Especialidad especialidad) {}
}
