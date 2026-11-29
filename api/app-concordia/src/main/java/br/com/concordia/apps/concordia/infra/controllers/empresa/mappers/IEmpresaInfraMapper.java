package br.com.concordia.apps.concordia.infra.controllers.empresa.mappers;

import br.com.concordia.apps.concordia.infra.controllers.empresa.dtos.EmpresaParcialRequest;
import br.com.concordia.apps.concordia.infra.controllers.empresa.dtos.EmpresaRequest;
import br.com.concordia.apps.concordia.infra.controllers.empresa.dtos.EmpresaResponse;
import br.com.concordia.apps.concordia.services.empresa.dtos.EmpresaInput;
import br.com.concordia.apps.concordia.services.empresa.dtos.EmpresaOutput;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface IEmpresaInfraMapper {
    EmpresaInput toInputDto(EmpresaRequest request);

    EmpresaInput toInputDto(EmpresaParcialRequest request);

    EmpresaResponse toResponseDto(EmpresaOutput output);

    List<EmpresaResponse> toResponseDto(List<EmpresaOutput> outputs);
}
