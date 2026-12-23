package pe.sanjuandedios.clinica.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.sanjuandedios.clinica.domain.InformeJunta;

public interface InformeJuntaRepository extends JpaRepository<InformeJunta, String> {

    /** Del más reciente al más antiguo. */
    List<InformeJunta> findByPacienteIdOrderByFechaDescAuditoriaCreadoEnDesc(String pacienteId);

    Optional<InformeJunta> findByIdAndPacienteId(String id, String pacienteId);

    /** Correlativo para generar ids legibles (ej. "junta-101"). */
    @Query(value = "SELECT nextval('tea_informe_junta_seq')", nativeQuery = true)
    long siguienteSecuencia();
}
