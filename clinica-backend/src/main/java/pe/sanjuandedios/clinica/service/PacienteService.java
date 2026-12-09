package pe.sanjuandedios.clinica.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.dto.CitaDTO.PacienteResumenDTO;
import pe.sanjuandedios.clinica.dto.PacienteDTO;
import pe.sanjuandedios.clinica.mapper.PacienteMapper;
import pe.sanjuandedios.clinica.repository.PacienteRepository;
import pe.sanjuandedios.clinica.repository.PacienteSpecs;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;

@Service
@RequiredArgsConstructor
public class PacienteService {

    /** Máximo de pacientes devueltos por una búsqueda. */
    private static final int MAX_RESULTADOS = 50;

    private final PacienteRepository pacienteRepository;
    private final PacienteMapper pacienteMapper;
    private final OrigenFicha origenFicha;

    /**
     * Paciente con ficha (tabla del módulo) o, en modo clínica, un paciente de la clínica que todavía no tiene ficha: se
     * muestra leyéndolo de la clínica y NO se guarda; eso ocurre al crear su ficha (abrir el primer ciclo).
     */
    @Transactional(readOnly = true)
    public PacienteDTO obtener(String id) {
        return pacienteRepository.findById(id)
                .map(pacienteMapper::toDto)
                .or(() -> origenFicha.pacienteSinFicha(id))
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente", id));
    }

    /**
     * Busca pacientes por nombre o número de historia: todas las palabras del texto deben aparecer (en cualquier
     * orden), sin distinguir mayúsculas ni tildes. Un texto vacío no devuelve resultados.
     */
    @Transactional(readOnly = true)
    public List<PacienteResumenDTO> buscar(String texto) {
        List<String> palabras = PacienteSpecs.palabras(texto);
        if (palabras.isEmpty()) {
            return List.of();
        }
        return pacienteRepository
                .findAll(PacienteSpecs.contieneTodas(palabras), PageRequest.of(0, MAX_RESULTADOS, Sort.by("nombres")))
                .map(pacienteMapper::toResumen)
                .getContent();
    }
}
