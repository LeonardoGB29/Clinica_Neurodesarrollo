package pe.sanjuandedios.clinica.auditoria;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.envers.ModifiedEntityNames;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

/**
 * Revisión de auditoría: una por transacción que escribe datos auditados. Registra quién hizo el cambio
 * (usuario, rol, profesional), cuándo (fecha) y desde dónde (IP, navegador, endpoint). Cada registro afectado
 * guarda su versión en la tabla espejo {@code <tabla>_aud} apuntando a esta revisión.
 */
@Entity
@Table(name = "tea_revision")
@RevisionEntity(RevisionAuditoriaListener.class)
@Getter
@NoArgsConstructor
public class RevisionAuditoria {

    static final int MAX_USER_AGENT = 300;
    static final int MAX_RUTA = 300;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @RevisionNumber
    private Long id;

    @RevisionTimestamp
    @Column(nullable = false)
    private Instant fecha;

    @Column(name = "usuario_id", length = 40)
    private String usuarioId;

    @Column(length = 60)
    private String usuario;

    @Column(length = 20)
    private String rol;

    @Column(name = "profesional_id", length = 40)
    private String profesionalId;

    @Column(length = 45)
    private String ip;

    @Column(name = "user_agent", length = MAX_USER_AGENT)
    private String userAgent;

    @Column(length = 10)
    private String metodo;

    @Column(length = MAX_RUTA)
    private String ruta;

    /** Entidades (nombre de clase) modificadas en esta revisión; Envers las completa al confirmar. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "tea_revision_entidad", joinColumns = @JoinColumn(name = "revision_id"))
    @Column(name = "entidad", length = 255)
    @ModifiedEntityNames
    private Set<String> entidades = new HashSet<>();

    void asignarAutor(String usuarioId, String usuario, String rol, String profesionalId) {
        this.usuarioId = usuarioId;
        this.usuario = usuario;
        this.rol = rol;
        this.profesionalId = profesionalId;
    }

    void asignarOrigen(String ip, String userAgent, String metodo, String ruta) {
        this.ip = ip;
        this.userAgent = recortar(userAgent, MAX_USER_AGENT);
        this.metodo = metodo;
        this.ruta = recortar(ruta, MAX_RUTA);
    }

    private static String recortar(String texto, int maximo) {
        return texto == null || texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
