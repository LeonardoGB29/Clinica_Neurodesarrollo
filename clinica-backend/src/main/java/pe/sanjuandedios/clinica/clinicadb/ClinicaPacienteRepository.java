package pe.sanjuandedios.clinica.clinicadb;

import java.sql.Date;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import pe.sanjuandedios.clinica.config.ClinicaHabilitada;
import pe.sanjuandedios.clinica.config.ClinicaProperties;

/**
 * Paciente de la clínica por código de persona. Solo SELECT sobre {@code sch_clinica}.
 *
 * <p>Solo se devuelven pacientes del programa: con al menos un tratamiento o servicio de Psicología en las especialidades
 * admitidas. Así un
 * profesional no puede traer (ni guardar en el módulo) a cualquier persona de la clínica adivinando un código.
 * La cobertura sale por las claves primarias de la cadena tratamiento → receta → orden → negociación (la misma de la
 * agenda), sin recorrer {@code tbl_ordatencion} por paciente.
 */
@Repository
@ClinicaHabilitada
@RequiredArgsConstructor
public class ClinicaPacienteRepository {

    private static final String SQL = """
            SELECT pac.paciente_cod AS persona_cod,
                   p.persona_apep, p.persona_apem, p.persona_nmb1,
                   p.persona_fecnac, p.persona_sexo,
                   pac.paciente_hstclinica_cod AS historia,
                   ap.persona_apep AS ap_apep, ap.persona_apem AS ap_apem, ap.persona_nmb1 AS ap_nmb1,
                   ap.persona_cel  AS ap_cel,  ap.persona_tel  AS ap_tel,
                   coalesce((SELECT np.negociacionprecio_dsc
                      FROM sch_clinica.tbl_tratamiento t2
                      INNER JOIN sch_clinica.tbl_recetamedsegus rms ON rms.recetamedsegus_cod = t2.tratamiento_rmseguscod
                      INNER JOIN sch_clinica.tbl_recetamed rm ON rm.recetamed_cod = rms.recetamedsegus_rmcod
                      INNER JOIN sch_clinica.tbl_ordatencion oa ON oa.ordatencion_cod = rm.recetamed_ordatenciondet_cod
                      INNER JOIN sch_clinica.tbl_negociacionprecio np
                              ON np.negociacionprecio_cod = oa.ordatencion_negprc_emp_aseg_ncod
                     WHERE t2.tratamiento_paciente_cod = pac.paciente_cod
                       AND t2.tratamiento_emcod IN (:especialidades)
                     ORDER BY t2.tratamiento_cod DESC
                     LIMIT 1),
                   (SELECT np.negociacionprecio_dsc
                      FROM sch_clinica.tbl_psicologia_serv ps2
                      INNER JOIN sch_clinica.tbl_ordatencion oa ON oa.ordatencion_cod = ps2.psicologia_serv_oacod
                      INNER JOIN sch_clinica.tbl_negociacionprecio np
                              ON np.negociacionprecio_cod = oa.ordatencion_negprc_emp_aseg_ncod
                     WHERE ps2.psicologia_serv_paciente_cod = pac.paciente_cod
                     ORDER BY ps2.psicologia_serv_cod DESC
                     LIMIT 1)) AS cobertura
            FROM sch_clinica.tbl_paciente pac
            LEFT JOIN sch_clinica.tbl_persona p ON p.persona_cod = pac.paciente_cod
            LEFT JOIN sch_clinica.tbl_persona ap ON ap.persona_cod = pac.paciente_apoderado
            WHERE pac.paciente_cod IN (:cods)
              AND (EXISTS (SELECT 1
                            FROM sch_clinica.tbl_tratamiento t
                           WHERE t.tratamiento_paciente_cod = pac.paciente_cod
                             AND t.tratamiento_emcod IN (:especialidades))
                OR EXISTS (SELECT 1
                             FROM sch_clinica.tbl_psicologia_serv ps
                             INNER JOIN sch_clinica.tbl_psicologia_serv_sesion pss
                                     ON pss.psicologia_serv_sesion_pscod = ps.psicologia_serv_cod
                            WHERE ps.psicologia_serv_paciente_cod = pac.paciente_cod
                              AND pss.psicologia_serv_sesion_emcod IN (:especialidades)))
            """;

    private final ClinicaDb db;
    private final ClinicaProperties props;

    public Optional<ClinicaPaciente> buscar(int personaCod) {
        return buscarVarios(List.of(personaCod)).stream().findFirst();
    }

    /** Varios pacientes en una sola consulta (los que no existen o no son del programa no salen). */
    public List<ClinicaPaciente> buscarVarios(Collection<Integer> personaCods) {
        if (personaCods.isEmpty() || props.especialidades().isEmpty()) {
            return List.of();
        }
        var params = new MapSqlParameterSource()
                .addValue("cods", personaCods)
                .addValue("especialidades", props.especialidades());
        return db.jdbc().query(SQL, params, (rs, n) -> {
            Date nac = rs.getDate("persona_fecnac");
            String nombreApoderado = NombresPersona.completo(
                    rs.getString("ap_apep"), rs.getString("ap_apem"), rs.getString("ap_nmb1"));
            int historia = rs.getInt("historia");
            boolean sinHistoria = rs.wasNull();   // justo después de leer la columna
            return new ClinicaPaciente(
                    rs.getInt("persona_cod"),
                    NombresPersona.dePaciente(rs.getInt("persona_cod"), rs.getString("persona_apep"),
                            rs.getString("persona_apem"), rs.getString("persona_nmb1")),
                    NombresPersona.iniciales(rs.getString("persona_apep"), rs.getString("persona_nmb1")),
                    sinHistoria ? null : historia,
                    nac == null ? null : nac.toLocalDate(),
                    ClinicaPaciente.sexoDe(rs.getString("persona_sexo")),
                    nombreApoderado.isEmpty() ? null : nombreApoderado,
                    primeroNoVacio(rs.getString("ap_cel"), rs.getString("ap_tel")),
                    vacioANulo(rs.getString("cobertura")));
        });
    }

    private static String primeroNoVacio(String... valores) {
        for (String v : valores) {
            String limpio = vacioANulo(v);
            if (limpio != null) {
                return limpio;
            }
        }
        return null;
    }

    private static String vacioANulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
