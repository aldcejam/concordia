package br.com.concordia.apps.concordia.services.obra;

import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraOutput;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface IObraMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "nivelMaximoFilhos", ignore = true)
    @Mapping(target = "cronogramas", ignore = true)
    @Mapping(target = "itensSinapi", ignore = true)
    ProjetoObra toEntity(ObraInput request, Empresa empresa);

    @Mapping(target = "id_empresa", source = "empresa.id")
    ObraOutput toOutputDto(ProjetoObra obra);

    List<ObraOutput> toOutputDto(List<ProjetoObra> obras);
}
