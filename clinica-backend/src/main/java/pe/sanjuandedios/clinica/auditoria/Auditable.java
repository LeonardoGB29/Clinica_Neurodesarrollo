package pe.sanjuandedios.clinica.auditoria;

/** Entidad con los 6 campos de auditoría (ver {@link Auditoria}). */
public interface Auditable {

    Auditoria getAuditoria();
}
