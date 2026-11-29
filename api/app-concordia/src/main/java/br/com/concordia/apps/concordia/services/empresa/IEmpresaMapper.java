package br.com.concordia.apps.concordia.services.empresa;

import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.services.empresa.dtos.EmpresaInput;
import br.com.concordia.apps.concordia.services.empresa.dtos.EmpresaOutput;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface IEmpresaMapper {
    Empresa toEntity(EmpresaInput request);

    EmpresaOutput toOutputDto(Empresa empresa);

    List<EmpresaOutput> toOutputDto(List<Empresa> empresa);
}
