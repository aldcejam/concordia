package br.com.concordia.apps.concordia.infra.controllers.obra.mappers;

import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ImportacaoObraResponse;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ObraParcialRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ObraRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ObraResponse;
import br.com.concordia.apps.concordia.services.obra.dtos.ImportacaoObraOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraOutput;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface IObraInfraMapper {
    ObraInput toInputDto(ObraRequest request);

    ObraInput toInputDto(ObraParcialRequest request);

    ObraResponse toResponseDto(ObraOutput output);

    List<ObraResponse> toResponseDto(List<ObraOutput> outputs);

    ImportacaoObraResponse toResponseDto(ImportacaoObraOutput output);
}
