package pe.sanjuandedios.clinica.auditoria;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

/**
 * Revisión de auditoría: una por transacción que escribe datos auditados. Registra solo quién hizo el cambio
 * (usuario), desde dónde (IP) y cuándo (fecha). Cada registro afectado guarda su versión en la tabla espejo
 * {@code <tabla>_aud} apuntando a esta revisión: la fecha de la primera es la de creación y la de la última, la de
 * modificación.
 */
@Entity
@Table(name = "tea_revision")
@RevisionEntity(RevisionAuditoriaListener.class)
@Getter
@NoArgsConstructor
public class RevisionAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @RevisionNumber
    private Long id;

    @RevisionTimestamp
    @Column(nullable = false)
    private Instant fecha;

    @Column(length = 60)
    private String usuario;

    @Column(length = 45)
    private String ip;

    void asignarUsuario(String usuario) {
        this.usuario = usuario;
    }

    void asignarIp(String ip) {
        this.ip = ip;
    }
}
