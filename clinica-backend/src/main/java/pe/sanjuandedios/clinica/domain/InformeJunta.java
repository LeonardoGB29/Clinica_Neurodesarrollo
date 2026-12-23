package pe.sanjuandedios.clinica.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.sanjuandedios.clinica.auditoria.Auditable;
import pe.sanjuandedios.clinica.auditoria.Auditoria;
import pe.sanjuandedios.clinica.auditoria.AuditoriaListener;

/**
 * Informe de una junta médica sobre un paciente. Lo redacta neuropediatría y lo leen todos los terapeutas para guiar la
 * evolución. El autor no es un {@link Profesional} del módulo (neuropediatría no tiene ficha propia): se guarda su nombre.
 */
@Entity
@EntityListeners(AuditoriaListener.class)
@Table(name = "tea_informe_junta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InformeJunta implements Auditable {

    @Id
    @Column(length = 40)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    /** Día de la junta. */
    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, columnDefinition = "text")
    private String informe;

    /** Qué deben ajustar las terapias (opcional). */
    @Column(columnDefinition = "text")
    private String indicaciones;

    @Column(name = "autor_nombre", nullable = false, length = 120)
    private String autorNombre;

    /** Quién creó y modificó el registro, cuándo y desde qué IP (ver AuditoriaListener). */
    @Embedded
    @Builder.Default
    private Auditoria auditoria = new Auditoria();
}
