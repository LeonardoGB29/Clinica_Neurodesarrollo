package pe.sanjuandedios.clinica.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import pe.sanjuandedios.clinica.dto.CitaDTO;
import pe.sanjuandedios.clinica.dto.DiaAgendaDTO;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;

/** Agenda de citas del usuario autenticado. Dos fuentes: tablas locales ({@link AgendaService}) o la BD de la clínica. */
public interface Agenda {

    /** Citas del día indicado (hoy si {@code fecha} es nulo), ordenadas por hora. */
    List<CitaDTO> citasDelDia(LocalDate fecha, UsuarioAutenticado usuario);

    /** Cantidad de citas por día del mes indicado (el actual si {@code mes} es nulo); solo días con citas. */
    List<DiaAgendaDTO> resumenDelMes(YearMonth mes, UsuarioAutenticado usuario);
}
