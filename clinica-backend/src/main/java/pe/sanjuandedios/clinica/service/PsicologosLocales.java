package pe.sanjuandedios.clinica.service;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.sanjuandedios.clinica.clinicadb.EspecialidadClinica;
import pe.sanjuandedios.clinica.config.ClinicaDeshabilitada;
import pe.sanjuandedios.clinica.dto.PsicologoDTO;
import pe.sanjuandedios.clinica.repository.ProfesionalRepository;

/** Modo local: los psicólogos son los profesionales de Terapia Conductual o de Aprendizaje. */
@Service
@ClinicaDeshabilitada
@RequiredArgsConstructor
public class PsicologosLocales implements Psicologos {

    private static final Set<String> PSICOLOGIA = Set.of(EspecialidadClinica.CONDUCTUAL, EspecialidadClinica.APRENDIZAJE);

    private final ProfesionalRepository profesionales;

    @Override
    @Transactional(readOnly = true)
    public List<PsicologoDTO> listar() {
        return profesionales.findAll().stream()
                .filter(p -> PSICOLOGIA.contains(p.getEspecialidad().getId()))
                .map(p -> new PsicologoDTO(p.getId(), p.getNombres(), null, null))
                .toList();
    }
}
