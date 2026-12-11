package pe.sanjuandedios.clinica.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Cita de la agenda con el resumen del paciente (lo justo para la lista "pacientes del día"). */
public record CitaDTO(
        Long id,
        LocalDate date,
        LocalTime time,
        int durationMinutes,
        /** scheduled | in-progress | attended | absent | cancelled */
        String status,
        String specialtyId,
        String specialtyName,
        String professionalName,
        PacienteResumenDTO patient,
        // Datos de la sesión en la clínica (solo con la fuente de la clínica; nulos en el modo local).
        Long treatmentId,
        Long prescriptionId,
        Long orderId,
        String procedureCode,
        String procedureName,
        String negotiation) {

    /** Datos básicos del paciente citado. */
    public record PacienteResumenDTO(
            String id, String fullName, String initials, String historyNumber, List<String> diagnoses) {}
}
