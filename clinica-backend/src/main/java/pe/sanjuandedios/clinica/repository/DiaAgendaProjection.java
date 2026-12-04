package pe.sanjuandedios.clinica.repository;

import java.time.LocalDate;

/** Resultado de agrupar las citas por día (proyección de la consulta; el servicio la convierte a DTO). */
public interface DiaAgendaProjection {

    LocalDate getFecha();

    long getTotal();
}
