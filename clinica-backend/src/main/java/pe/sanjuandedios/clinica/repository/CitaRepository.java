package pe.sanjuandedios.clinica.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.sanjuandedios.clinica.domain.Cita;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    /** Citas de un día de todos los profesionales (coordinación / sistemas), por hora. */
    @EntityGraph(attributePaths = {"paciente", "profesional", "especialidad"})
    List<Cita> findByFechaOrderByHoraAscIdAsc(LocalDate fecha);

    /** Citas de un día de un profesional, por hora. */
    @EntityGraph(attributePaths = {"paciente", "profesional", "especialidad"})
    List<Cita> findByFechaAndProfesionalIdOrderByHoraAscIdAsc(LocalDate fecha, String profesionalId);

    @Query("""
            select c.fecha as fecha, count(c) as total
            from Cita c
            where c.fecha between :desde and :hasta
            group by c.fecha
            order by c.fecha
            """)
    List<DiaAgendaProjection> contarPorDia(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("""
            select c.fecha as fecha, count(c) as total
            from Cita c
            where c.fecha between :desde and :hasta and c.profesional.id = :profesionalId
            group by c.fecha
            order by c.fecha
            """)
    List<DiaAgendaProjection> contarPorDiaDeProfesional(@Param("desde") LocalDate desde,
                                                        @Param("hasta") LocalDate hasta,
                                                        @Param("profesionalId") String profesionalId);
}
