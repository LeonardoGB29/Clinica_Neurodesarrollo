package pe.sanjuandedios.clinica.domain;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/**
 * Objetivo activado en un ciclo (máx. 3 activos por ciclo).
 * lineaBase: % de éxito en la evaluación inicial; meta: % esperado al cierre (nivel 0 de la escala GAS).
 */
@Entity
@EntityListeners(AuditoriaListener.class)
@Table(name = "tea_objetivo_ciclo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ObjetivoCiclo implements Auditable {

    @Id
    @Column(length = 40)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ciclo_id", nullable = false)
    private Ciclo ciclo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "banco_objetivo_id", nullable = false)
    private BancoObjetivo bancoObjetivo;

    @Column(name = "linea_base", nullable = false)
    private int lineaBase;

    @Column(nullable = false)
    private int meta;

    /** Sesión del ciclo en la que se activó el objetivo. */
    @Column(name = "sesion_inicio", nullable = false)
    private int sesionInicio;

    /** Posición 1..3 entre los objetivos activos del ciclo. */
    @Column(nullable = false)
    private int orden;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "retirado_en")
    private Instant retiradoEn;

    /** Quién creó y modificó el registro, cuándo y desde qué IP (ver AuditoriaListener). */
    @Embedded
    @Builder.Default
    private Auditoria auditoria = new Auditoria();

    /** Subobjetivos (pasos) vigentes del objetivo, en orden. */
    @Builder.Default
    @OneToMany(mappedBy = "objetivoCiclo", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @SQLRestriction("activo")
    @OrderBy("orden ASC")
    private List<PasoObjetivo> pasos = new ArrayList<>();

    /** Agrega un paso al final (usado al activar el objetivo con los pasos del banco). */
    public PasoObjetivo agregarPaso(String id, String texto) {
        PasoObjetivo paso = PasoObjetivo.builder()
                .id(id)
                .objetivoCiclo(this)
                .texto(texto)
                .orden(pasos.size() + 1)
                .activo(true)
                .build();
        pasos.add(paso);
        return paso;
    }

    /** Retira el objetivo del ciclo conservando el historial de evaluaciones. */
    public void retirar() {
        this.activo = false;
        this.retiradoEn = Instant.now();
    }
}
