package pe.sanjuandedios.clinica.service;

import java.util.Collection;
import java.util.Optional;
import pe.sanjuandedios.clinica.domain.Paciente;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.dto.PacienteDTO;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/**
 * De dónde salen los pacientes y profesionales que aún no están en las tablas del módulo ({@code tea_paciente},
 * {@code tea_profesional}).
 *
 * <p>Modo local: de ningún lado (si no existen, 404). Modo clínica: de la base de la clínica, y se copian al módulo
 * <b>al ver la agenda</b> ({@link #registrarAgenda}): el profesional que entra y los pacientes nuevos que aparecen en ella.
 * Como respaldo, un paciente que no esté en ninguna agenda (p. ej. uno que se busca) se muestra leyéndolo de la clínica
 * sin guardar nada, y se guarda recién al crear su ficha (abrir su primer ciclo).
 *
 * <p>Los métodos {@code crear…} se invocan solo cuando la fila falta y dentro de la transacción de quien escribe, de modo
 * que si esa operación falla (sin permiso, regla de negocio…) no queda nada guardado.
 */
public interface OrigenFicha {

    /**
     * Copia al módulo, si faltan, al profesional y a los pacientes de la agenda que se está viendo. Es "mejor esfuerzo":
     * nunca lanza, porque la agenda debe cargar aunque una copia falle (queda registrado en el log y se reintenta en la
     * siguiente consulta). Cada copia va en su propia transacción.
     */
    void registrarAgenda(UsuarioAutenticado usuario, Collection<String> pacienteIds);

    /** Paciente sin ficha, para mostrarlo (NO guarda nada). Vacío si no existe o no es del programa. */
    Optional<PacienteDTO> pacienteSinFicha(String pacienteId);

    /** Guarda la ficha del paciente en {@code tea_paciente} con los datos de origen. 404 si no existe. */
    Paciente crearFichaDePaciente(String pacienteId);

    /** Guarda en {@code tea_profesional} al profesional del usuario autenticado. 404 si no se puede. */
    Profesional crearProfesional(UsuarioAutenticado usuario);
}
