package pe.sanjuandedios.clinica.auditoria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceUnitUtil;
import jakarta.persistence.metamodel.SingularAttribute;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Autor;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Cambio;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Origen;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Revision;
import pe.sanjuandedios.clinica.dto.AuditoriaDTO.Version;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;
import pe.sanjuandedios.clinica.web.error.ValidacionException;

/** Consulta de la auditoría de versiones: historial de un registro y revisiones por período o usuario. */
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    static final int MAX_REVISIONES = 200;
    static final int DIAS_POR_DEFECTO = 7;

    private final EntityManager entityManager;
    private final RevisionAuditoriaRepository revisionRepository;
    private final Clock clock;

    /** Todas las versiones de un registro, de la primera a la última, con lo que cambió en cada una. */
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

        List<Version> versiones = new ArrayList<>();
        Map<String, Object> anterior = Map.of();
        for (Object[] fila : filas) {
            RevisionAuditoria revision = (RevisionAuditoria) fila[1];
            RevisionType tipo = (RevisionType) fila[2];
            Map<String, Object> datos = foto(fila[0], entidad.getClase());
            versiones.add(new Version(versiones.size() + 1, revision.getId(), tipoCambio(tipo), revision.getFecha(),
                    autor(revision), origen(revision), diferencias(anterior, datos), datos));
            anterior = datos;
        }
        return versiones;
    }

    /**
     * Revisiones (cambios confirmados) entre {@code desde} y {@code hasta}, ambos inclusive, en días de la clínica.
     * Por defecto, los últimos {@value #DIAS_POR_DEFECTO} días. Devuelve como máximo {@value #MAX_REVISIONES}.
     */
    @Transactional(readOnly = true)
    public List<Revision> revisiones(LocalDate desde, LocalDate hasta, String usuario) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now(clock);
        LocalDate inicio = desde != null ? desde : fin.minusDays(DIAS_POR_DEFECTO - 1L);
        if (inicio.isAfter(fin)) {
            throw new ValidacionException("La fecha 'desde' no puede ser posterior a 'hasta'.");
        }
        String filtroUsuario = usuario == null || usuario.isBlank() ? null : usuario.trim();
        return revisionRepository.buscar(
                        inicio.atStartOfDay(clock.getZone()).toInstant(),
                        fin.plusDays(1).atStartOfDay(clock.getZone()).toInstant(),
                        filtroUsuario,
                        Limit.of(MAX_REVISIONES))
                .stream()
                .map(r -> new Revision(r.getId(), r.getFecha(), autor(r), origen(r), nombresEntidades(r)))
                .toList();
    }

    // ------------------------------------------------------------------ internos

    /** Campos simples del registro; las relaciones se muestran por su id (sin cargarlas). Orden alfabético. */
    private Map<String, Object> foto(Object registro, Class<?> clase) {
        PersistenceUnitUtil util = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();
        Map<String, Object> datos = new TreeMap<>();
        for (SingularAttribute<?, ?> atributo : entityManager.getMetamodel().entity(clase).getSingularAttributes()) {
            Object valor = leer(registro, (Field) atributo.getJavaMember());
            if (atributo.isAssociation() && valor != null) {
                valor = util.getIdentifier(valor);
            }
            datos.put(atributo.getName(), valor);
        }
        return datos;
    }

    private static Object leer(Object registro, Field campo) {
        try {
            campo.setAccessible(true);
            return campo.get(registro);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("No se pudo leer el campo auditado " + campo.getName(), e);
        }
    }

    private static List<Cambio> diferencias(Map<String, Object> antes, Map<String, Object> despues) {
        List<Cambio> cambios = new ArrayList<>();
        despues.forEach((campo, valor) -> {
            Object previo = antes.get(campo);
            if (!Objects.equals(previo, valor)) {
                cambios.add(new Cambio(campo, previo, valor));
            }
        });
        return cambios;
    }

    private static String tipoCambio(RevisionType tipo) {
        return switch (tipo) {
            case ADD -> "CREADO";
            case MOD -> "MODIFICADO";
            case DEL -> "ELIMINADO";
        };
    }

    private static Autor autor(RevisionAuditoria r) {
        return new Autor(r.getUsuarioId(), r.getUsuario(), r.getRol(), r.getProfesionalId());
    }

    private static Origen origen(RevisionAuditoria r) {
        return new Origen(r.getIp(), r.getUserAgent(), r.getMetodo(), r.getRuta());
    }

    private static List<String> nombresEntidades(RevisionAuditoria r) {
        return r.getEntidades().stream()
                .map(clase -> EntidadAuditada.nombreDeClase(clase).orElse(clase))
                .sorted()
                .toList();
    }
}
