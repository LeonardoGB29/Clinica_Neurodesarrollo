package pe.sanjuandedios.clinica.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.domain.Ciclo;
import pe.sanjuandedios.clinica.domain.EstadoCiclo;
import pe.sanjuandedios.clinica.domain.ObjetivoCiclo;
import pe.sanjuandedios.clinica.domain.Sesion;
import pe.sanjuandedios.clinica.dto.CicloDTO;
import pe.sanjuandedios.clinica.dto.EvaluacionTerapiaDTO;
import pe.sanjuandedios.clinica.mapper.ObjetivoMapper;
import pe.sanjuandedios.clinica.mapper.SesionMapper;
import pe.sanjuandedios.clinica.repository.CicloRepository;
import pe.sanjuandedios.clinica.repository.PacienteRepository;
import pe.sanjuandedios.clinica.repository.SesionRepository;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;

/**
 * Evaluación del paciente en todas sus terapias a la fecha de una junta. Se reconstruye con las sesiones (que no se
 * modifican una vez guardadas), así un informe antiguo sigue mostrando cómo estaba el paciente ese día. La línea base y
 * la meta son las actuales: no se guarda su historial.
 */
@Service
@RequiredArgsConstructor
public class EvaluacionJuntaService {

    private final PacienteRepository pacientes;
    private final CicloRepository ciclos;
    private final SesionRepository sesiones;
    private final OrigenFicha origenFicha;
    private final ObjetivoMapper objetivoMapper;
    private final SesionMapper sesionMapper;
    /** Reloj en la zona de la clínica (America/Lima). */
    private final Clock clock;

    /** El último ciclo de cada especialidad iniciado hasta {@code fecha} (hoy si es nula), abierto o cerrado. */
    @Transactional(readOnly = true)
    public List<EvaluacionTerapiaDTO> obtener(String pacienteId, LocalDate fecha) {
        if (!pacientes.existsById(pacienteId)) {
            if (origenFicha.pacienteSinFicha(pacienteId).isPresent()) {
                return List.of();
            }
            throw new RecursoNoEncontradoException("Paciente", pacienteId);
        }
        LocalDate hasta = fecha != null ? fecha : LocalDate.now(clock);
        // A igual fecha de inicio gana el abierto: es el que siguió al que se cerró ese mismo día.
        Comparator<Ciclo> antiguedad = Comparator.comparing(Ciclo::getFechaInicio).thenComparing(Ciclo::estaAbierto);
        List<Ciclo> ultimos = ciclos.findByPacienteIdAndFechaInicioLessThanEqual(pacienteId, hasta).stream()
                .collect(Collectors.toMap(c -> c.getEspecialidad().getId(), Function.identity(),
                        BinaryOperator.maxBy(antiguedad)))
                .values().stream()
                .sorted(Comparator.comparingInt(c -> c.getEspecialidad().getOrden()))
                .toList();
        if (ultimos.isEmpty()) {
            return List.of();
        }
        Map<String, List<Sesion>> porCiclo = sesiones
                .findByCicloIdInOrderByNumeroAsc(ultimos.stream().map(Ciclo::getId).toList()).stream()
                .filter(s -> !s.getFecha().isAfter(hasta))
                .collect(Collectors.groupingBy(s -> s.getCiclo().getId()));
        return ultimos.stream()
                .map(c -> evaluar(c, porCiclo.getOrDefault(c.getId(), List.of()), hasta))
                .toList();
    }

    private EvaluacionTerapiaDTO evaluar(Ciclo ciclo, List<Sesion> registradas, LocalDate hasta) {
        boolean cerrado = !ciclo.estaAbierto()
                && (ciclo.getFechaCierre() == null || !ciclo.getFechaCierre().isAfter(hasta));
        int ultima = registradas.isEmpty() ? 0 : registradas.get(registradas.size() - 1).getNumero();
        int actual = Math.min(ultima + 1, ciclo.getTotalSesiones());
        List<ObjetivoCiclo> vigentes = ciclo.getObjetivos().stream()
                .filter(o -> estabaVigente(o, actual, hasta))
                .sorted(Comparator.comparingInt(ObjetivoCiclo::getOrden))
                .toList();
        CicloDTO dto = new CicloDTO(ciclo.getId(), ciclo.getPaciente().getId(), ciclo.getEspecialidad().getId(),
                ciclo.getProfesional().getId(), ciclo.getFechaInicio(), ciclo.getTotalSesiones(), actual,
                ciclo.getFrecuencia(), ciclo.getMaxObjetivos(),
                (cerrado ? EstadoCiclo.CERRADO : EstadoCiclo.ABIERTO).toApi(),
                cerrado ? ciclo.getFechaCierre() : null, objetivoMapper.toDtoList(vigentes));
        return new EvaluacionTerapiaDTO(ciclo.getEspecialidad().getId(), ciclo.getProfesional().getNombres(), dto,
                sesionMapper.toDtoList(registradas));
    }

    private boolean estabaVigente(ObjetivoCiclo objetivo, int sesionActual, LocalDate hasta) {
        if (objetivo.getSesionInicio() > sesionActual) {
            return false;
        }
        return objetivo.isActivo() || (objetivo.getRetiradoEn() != null
                && objetivo.getRetiradoEn().atZone(clock.getZone()).toLocalDate().isAfter(hasta));
    }
}
