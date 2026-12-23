package pe.sanjuandedios.clinica.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import pe.sanjuandedios.clinica.dto.CitaDTO;
import pe.sanjuandedios.clinica.dto.DiaAgendaDTO;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/** Agenda de citas del usuario autenticado. Dos fuentes: tablas locales ({@link AgendaService}) o la BD de la clínica. */
public interface Agenda {

    /** Citas del día indicado (hoy si {@code fecha} es nulo), ordenadas por hora. */
    List<CitaDTO> citasDelDia(LocalDate fecha, UsuarioAutenticado usuario);

    /**
     * Todas las citas de la semana (lunes a domingo) de {@code fecha} (la de hoy si es nula), por fecha y hora. Con esta
     * única consulta la pantalla arma el día elegido, las marcas del calendario y la búsqueda por paciente.
     */
    List<CitaDTO> citasDeSemana(LocalDate fecha, UsuarioAutenticado usuario);

    /**
     * Cantidad de citas por día de la semana (lunes a domingo) de {@code fecha} (la de hoy si es nula); solo días con
     * citas.
     */
    List<DiaAgendaDTO> resumenDeSemana(LocalDate fecha, UsuarioAutenticado usuario);

    /**
     * Citas de los pacientes cuyo nombre o historia clínica coincide con el texto, en la semana de {@code fecha}
     * (la de hoy si es nula), por fecha.
     */
    List<CitaDTO> buscarPorPaciente(String texto, LocalDate fecha, UsuarioAutenticado usuario);

    /** Lunes de la semana de la fecha: la agenda nunca consulta más de una semana a la vez. */
    static LocalDate lunesDe(LocalDate fecha) {
        return fecha.with(DayOfWeek.MONDAY);
    }
}
