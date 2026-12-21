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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Subobjetivo (paso) de un objetivo del ciclo. Ej.: para "Escribir su nombre" → permanecer sentado,
 * agarrar el lápiz, escribir. El texto del paso se puede editar; al retirarlo se marca como inactivo
 * para conservar sus evaluaciones.
 */
@Entity
@EntityListeners(AuditoriaListener.class)
@Table(name = "tea_paso_objetivo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasoObjetivo implements Auditable {

    @Id
    @Column(length = 40)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "objetivo_ciclo_id", nullable = false)
    private ObjetivoCiclo objetivoCiclo;

    @Column(nullable = false, length = 200)
    private String texto;

    @Column(nullable = false)
    private int orden;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    /** Quién creó y modificó el registro, cuándo y desde qué IP (ver AuditoriaListener). */
    @Embedded
    @Builder.Default
    private Auditoria auditoria = new Auditoria();
}
