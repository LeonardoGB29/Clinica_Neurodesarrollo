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

    /** Citas entre dos fechas (ambas incluidas) de todos los profesionales, por fecha y hora. */
    @EntityGraph(attributePaths = {"paciente", "profesional", "especialidad"})
    List<Cita> findByFechaBetweenOrderByFechaAscHoraAscIdAsc(LocalDate desde, LocalDate hasta);

    /** Citas entre dos fechas (ambas incluidas) de un profesional, por fecha y hora. */
    @EntityGraph(attributePaths = {"paciente", "profesional", "especialidad"})
    List<Cita> findByFechaBetweenAndProfesionalIdOrderByFechaAscHoraAscIdAsc(LocalDate desde, LocalDate hasta,
                                                                             String profesionalId);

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

    /** Citas entre dos fechas de los pacientes cuyo nombre contiene el texto o cuya historia clínica es el texto. */
    @EntityGraph(attributePaths = {"paciente", "profesional", "especialidad"})
    @Query("""
            select c from Cita c
            where c.fecha between :desde and :hasta
              and (:profesionalId is null or c.profesional.id = :profesionalId)
              and (upper(c.paciente.nombres) like upper(concat('%', :texto, '%')) or c.paciente.nroHistoria = :texto)
            order by c.fecha, c.hora, c.id
            """)
    List<Cita> buscarPorPaciente(@Param("texto") String texto,
                                 @Param("desde") LocalDate desde,
                                 @Param("hasta") LocalDate hasta,
                                 @Param("profesionalId") String profesionalId);
}
