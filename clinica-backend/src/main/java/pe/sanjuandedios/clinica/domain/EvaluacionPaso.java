package pe.sanjuandedios.clinica.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

/**
 * Evaluación de un subobjetivo (paso) en una sesión. Guarda el texto del paso al momento de la sesión,
 * de modo que el historial no cambia si el paso se edita después.
 */
@Entity
@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
@Table(name = "tea_evaluacion_paso")
@Immutable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluacionPaso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sesion_id", nullable = false)
    private Sesion sesion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paso_objetivo_id", nullable = false)
    private PasoObjetivo pasoObjetivo;

    @Column(nullable = false, length = 200)
    private String texto;

    @Column(nullable = false)
    private int aciertos;

    @Column(nullable = false)
    private int intentos;
}
