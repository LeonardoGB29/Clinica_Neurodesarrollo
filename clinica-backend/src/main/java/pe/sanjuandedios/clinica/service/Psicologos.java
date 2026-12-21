package pe.sanjuandedios.clinica.service;

import java.util.List;
import pe.sanjuandedios.clinica.dto.PsicologoDTO;

/** Psicólogos del centro (sin la especialidad asignada): de la clínica o de las tablas locales. */
public interface Psicologos {

    List<PsicologoDTO> listar();
}
