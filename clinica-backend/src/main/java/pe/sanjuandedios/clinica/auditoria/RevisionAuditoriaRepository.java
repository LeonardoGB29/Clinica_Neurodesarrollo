package pe.sanjuandedios.clinica.auditoria;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RevisionAuditoriaRepository extends JpaRepository<RevisionAuditoria, Long> {

    /** Revisiones en [desde, hasta), de la más reciente a la más antigua; {@code usuario} null = todos. */
    @EntityGraph(attributePaths = "entidades")
    @Query("""
            select r from RevisionAuditoria r
            where r.fecha >= :desde and r.fecha < :hasta
              and (:usuario is null or lower(r.usuario) = lower(cast(:usuario as string)))
            order by r.fecha desc, r.id desc""")
    List<RevisionAuditoria> buscar(Instant desde, Instant hasta, String usuario, Limit limite);
}
