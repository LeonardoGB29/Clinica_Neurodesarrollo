package pe.sanjuandedios.clinica.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.sanjuandedios.clinica.domain.PasoObjetivo;

public interface PasoObjetivoRepository extends JpaRepository<PasoObjetivo, String> {

    List<PasoObjetivo> findByObjetivoCicloIdAndActivoTrueOrderByOrdenAsc(String objetivoCicloId);

    Optional<PasoObjetivo> findByIdAndObjetivoCicloId(String id, String objetivoCicloId);

    /** Pasos activos de los objetivos activos del ciclo (para validar las evaluaciones de la sesión). */
    @Query("select p from PasoObjetivo p join fetch p.objetivoCiclo o "
            + "where o.ciclo.id = :cicloId and o.activo = true and p.activo = true order by o.orden, p.orden")
    List<PasoObjetivo> findActivosDelCiclo(String cicloId);

    /** Correlativo para generar ids legibles de pasos (ej. "paso-101"). */
    @Query(value = "SELECT nextval('tea_paso_objetivo_seq')", nativeQuery = true)
    long siguienteSecuencia();
}
