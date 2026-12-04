package pe.sanjuandedios.clinica.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pe.sanjuandedios.clinica.domain.Cita;
import pe.sanjuandedios.clinica.dto.CitaDTO;

@Mapper(uses = PacienteMapper.class)
public interface CitaMapper {

    @Mapping(target = "date", source = "fecha")
    @Mapping(target = "time", source = "hora")
    @Mapping(target = "durationMinutes", source = "duracionMin")
    @Mapping(target = "status", expression = "java(cita.getEstado().toApi())")
    @Mapping(target = "specialtyId", source = "especialidad.id")
    @Mapping(target = "specialtyName", source = "especialidad.nombre")
    @Mapping(target = "professionalName", source = "profesional.nombres")
    @Mapping(target = "patient", source = "paciente")
    CitaDTO toDto(Cita cita);
}
