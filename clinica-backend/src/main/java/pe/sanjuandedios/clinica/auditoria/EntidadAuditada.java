package pe.sanjuandedios.clinica.auditoria;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;
import lombok.Getter;
import pe.sanjuandedios.clinica.domain.BancoObjetivo;
import pe.sanjuandedios.clinica.domain.Ciclo;
import pe.sanjuandedios.clinica.domain.EvaluacionObjetivo;
import pe.sanjuandedios.clinica.domain.EvaluacionPaso;
import pe.sanjuandedios.clinica.domain.NotaCompartida;
import pe.sanjuandedios.clinica.domain.ObjetivoCiclo;
import pe.sanjuandedios.clinica.domain.Paciente;
import pe.sanjuandedios.clinica.domain.PasoObjetivo;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.domain.ResultadoGas;
import pe.sanjuandedios.clinica.domain.Sesion;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;
import pe.sanjuandedios.clinica.web.error.ValidacionException;

/** Entidades con auditoría de versiones y el nombre con que se consultan en {@code /api/v1/auditoria/{entidad}/{id}}. */
@Getter
public enum EntidadAuditada {

    PACIENTE("paciente", Paciente.class, EntidadAuditada::texto),
    PROFESIONAL("profesional", Profesional.class, EntidadAuditada::texto),
    BANCO_OBJETIVO("banco-objetivo", BancoObjetivo.class, EntidadAuditada::texto),
    CICLO("ciclo", Ciclo.class, EntidadAuditada::texto),
    OBJETIVO("objetivo", ObjetivoCiclo.class, EntidadAuditada::texto),
    PASO("paso", PasoObjetivo.class, EntidadAuditada::texto),
    SESION("sesion", Sesion.class, EntidadAuditada::numerico),
    EVALUACION_OBJETIVO("evaluacion-objetivo", EvaluacionObjetivo.class, EntidadAuditada::numerico),
    EVALUACION_PASO("evaluacion-paso", EvaluacionPaso.class, EntidadAuditada::numerico),
    RESULTADO_GAS("resultado-gas", ResultadoGas.class, EntidadAuditada::numerico),
    NOTA("nota", NotaCompartida.class, EntidadAuditada::texto);

    private final String nombre;
    private final Class<?> clase;
    private final Function<String, Object> conversorId;

    EntidadAuditada(String nombre, Class<?> clase, Function<String, Object> conversorId) {
        this.nombre = nombre;
        this.clase = clase;
        this.conversorId = conversorId;
    }

    public Object convertirId(String id) {
        return conversorId.apply(id);
    }

    public static EntidadAuditada desdeNombre(String nombre) {
        return Arrays.stream(values())
                .filter(e -> e.nombre.equalsIgnoreCase(nombre))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("Entidad auditada", nombre));
    }

    /** Nombre público a partir del nombre de clase que guarda Envers en {@code tea_revision_entidad}. */
    public static Optional<String> nombreDeClase(String nombreClase) {
        return Arrays.stream(values())
                .filter(e -> e.clase.getName().equals(nombreClase))
                .map(EntidadAuditada::getNombre)
                .findFirst();
    }

    private static Object texto(String id) {
        return id;
    }

    private static Object numerico(String id) {
        try {
            return Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new ValidacionException("El id debe ser numérico: " + id);
        }
    }
}
