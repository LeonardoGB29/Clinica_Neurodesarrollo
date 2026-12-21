package pe.sanjuandedios.clinica.clinicadb;

import java.time.LocalDateTime;

/** Una sesión programada de la agenda (columnas de "CONSULTA PARA VISUALIZAR LA AGENDA POR TECNÓLOGO"). */
public record SesionAgenda(
        int sesionCod,
        LocalDateTime fechaProgramada,
        Integer duracionMin,
        /** 0 = pendiente, 1 = asistió, 2 = cancelada/reprogramada (a confirmar con la clínica). */
        Integer asistencia,
        int tratamientoCod,
        Integer recetaCod,
        Integer ordenCod,
        int pacienteCod,
        String pacienteNombre,
        String pacienteIniciales,
        Integer historiaClinica,
        String segusCod,
        String segusDescripcion,
        int profesionalCod,
        String profesionalNombre,
        int especialidadCod,
        String especialidadDsc,
        String negociacion) {}
