package pe.sanjuandedios.clinica.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Embedded;
import jakarta.persistence.EntityListeners;
import pe.sanjuandedios.clinica.auditoria.Auditoria;
import pe.sanjuandedios.clinica.auditoria.AuditoriaListener;
import pe.sanjuandedios.clinica.auditoria.Auditable;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Objetivo del banco de una especialidad; reutilizable en futuros ciclos. */
@Entity
@EntityListeners(AuditoriaListener.class)
@Table(name = "tea_banco_objetivo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BancoObjetivo implements Auditable {

    @Id
    @Column(length = 40)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "especialidad_id", nullable = false)
    private Especialidad especialidad;

    @Column(nullable = false, length = 300)
    private String texto;

    /** Pasos (subobjetivos) sugeridos; se copian al activar el objetivo en un ciclo. */
    @Builder.Default
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> pasos = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creado_por")
    private Profesional creadoPor;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    /** Quién creó y modificó el registro, cuándo y desde qué IP (ver AuditoriaListener). */
    @Embedded
    @Builder.Default
    private Auditoria auditoria = new Auditoria();
}
