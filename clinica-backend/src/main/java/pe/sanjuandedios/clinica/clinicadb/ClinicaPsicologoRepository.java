package pe.sanjuandedios.clinica.clinicadb;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.dto.PsicologoDTO;
import pe.sanjuandedios.clinica.service.Psicologos;

/** Psicólogos de la clínica con cuenta de usuario (especialidad 96). Solo SELECT sobre {@code sch_clinica}. */
@Repository
@ClinicaHabilitada
@RequiredArgsConstructor
public class ClinicaPsicologoRepository implements Psicologos {

    private static final String SQL = """
            SELECT DISTINCT per.persona_cod, per.persona_apep, per.persona_apem, per.persona_nmb1, usu.usuario_cuenta
            FROM sch_clinica.tbl_profatencion_espmedica espp
            INNER JOIN sch_clinica.tbl_persona per ON per.persona_cod = espp.profatencion_espmedica_pacod
            INNER JOIN sch_clinica.tbl_usuario usu ON usu.usuario_persona_cod = per.persona_cod
            WHERE espp.profatencion_espmedica_emcod = 96
            ORDER BY per.persona_apep, per.persona_apem, per.persona_nmb1
            """;

    private final ClinicaDb db;

    @Override
    public List<PsicologoDTO> listar() {
        return db.jdbc().query(SQL, (rs, n) -> new PsicologoDTO(
                String.valueOf(rs.getInt("persona_cod")),
                NombresPersona.completo(rs.getString("persona_apep"), rs.getString("persona_apem"),
                        rs.getString("persona_nmb1")),
                rs.getString("usuario_cuenta"),
                null));
    }
}
