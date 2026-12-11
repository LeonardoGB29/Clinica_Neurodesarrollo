package pe.sanjuandedios.clinica.service;

import java.util.Collection;
import java.util.Optional;
import org.springframework.stereotype.Component;
import pe.sanjuandedios.clinica.config.ClinicaDeshabilitada;
import pe.sanjuandedios.clinica.domain.Paciente;
import pe.sanjuandedios.clinica.domain.Profesional;
import pe.sanjuandedios.clinica.dto.PacienteDTO;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.RecursoNoEncontradoException;

/** Modo local: todo vive en las tablas del módulo, no hay otro origen. */
@Component
@ClinicaDeshabilitada
public class OrigenFichaLocal implements OrigenFicha {

    @Override
    public void registrarAgenda(UsuarioAutenticado usuario, Collection<String> pacienteIds) {
        // Nada que copiar: la agenda local ya sale de las tablas del módulo.
    }

    @Override
    public Optional<PacienteDTO> pacienteSinFicha(String pacienteId) {
        return Optional.empty();
    }

    @Override
    public Paciente crearFichaDePaciente(String pacienteId) {
        throw new RecursoNoEncontradoException("Paciente", pacienteId);
    }

    @Override
    public Profesional crearProfesional(UsuarioAutenticado usuario) {
        throw new RecursoNoEncontradoException("Profesional", usuario.getProfesionalId());
    }
}
