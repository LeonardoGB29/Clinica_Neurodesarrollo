package pe.sanjuandedios.clinica.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pe.sanjuandedios.clinica.domain.BancoObjetivo;
import pe.sanjuandedios.clinica.domain.ObjetivoCiclo;
import pe.sanjuandedios.clinica.domain.PasoObjetivo;
import pe.sanjuandedios.clinica.dto.BancoObjetivoDTO;
import pe.sanjuandedios.clinica.dto.ObjetivoActivoDTO;
import pe.sanjuandedios.clinica.dto.PasoDTO;

@Mapper
public interface ObjetivoMapper {

    @Mapping(target = "bankId", source = "bancoObjetivo.id")
    @Mapping(target = "text", source = "bancoObjetivo.texto")
    @Mapping(target = "baseline", source = "lineaBase")
    @Mapping(target = "target", source = "meta")
    @Mapping(target = "addedInSession", source = "sesionInicio")
    @Mapping(target = "order", source = "orden")
    @Mapping(target = "steps", source = "pasos")
    ObjetivoActivoDTO toDto(ObjetivoCiclo objetivo);

    @Mapping(target = "text", source = "texto")
    @Mapping(target = "order", source = "orden")
    PasoDTO toDto(PasoObjetivo paso);

    List<PasoDTO> toPasoDtoList(List<PasoObjetivo> pasos);

    List<ObjetivoActivoDTO> toDtoList(List<ObjetivoCiclo> objetivos);

    @Mapping(target = "specialtyId", source = "especialidad.id")
    @Mapping(target = "text", source = "texto")
    @Mapping(target = "steps", source = "pasos")
    BancoObjetivoDTO toDto(BancoObjetivo bancoObjetivo);

    List<BancoObjetivoDTO> toBancoDtoList(List<BancoObjetivo> bancoObjetivos);
}
