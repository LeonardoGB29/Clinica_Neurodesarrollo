package pe.sanjuandedios.clinica.auditoria;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Version;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;

/** Consulta de la auditoría de versiones: historial de un registro (usuario, IP, fecha de creación y de modificación). */
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final EntityManager entityManager;

    /**
     * Todas las versiones de un registro, de la primera a la última. La fecha de creación es la de la primera
     * versión (igual en todas); la de modificación, la de cada versión.
     */
    @Transactional(readOnly = true)
    public List<Version> historial(String nombreEntidad, String id) {
        EntidadAuditada entidad = EntidadAuditada.desdeNombre(nombreEntidad);
        @SuppressWarnings("unchecked")
        List<Object[]> filas = AuditReaderFactory.get(entityManager).createQuery()
                .forRevisionsOfEntity(entidad.getClase(), false, true)
                .add(AuditEntity.id().eq(entidad.convertirId(id)))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        if (filas.isEmpty()) {
            throw new RecursoNoEncontradoException("No hay historial de %s %s.".formatted(entidad.getNombre(), id));
        }

        Instant creacion = ((RevisionAuditoria) filas.get(0)[1]).getFecha();
        List<Version> versiones = new ArrayList<>();
        for (Object[] fila : filas) {
            RevisionAuditoria revision = (RevisionAuditoria) fila[1];
            versiones.add(new Version(versiones.size() + 1, revision.getUsuario(), revision.getIp(), creacion,
                    revision.getFecha()));
        }
        return versiones;
    }
}
