package br.com.concordia.apps.devflow.port;

import br.com.chronos.port.IRepositorioProjeto;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IProjetoSoftwareRepository extends IRepositorioProjeto<ProjetoDevFlow> {

    @Override
    ProjetoDevFlow save(ProjetoDevFlow projeto);

    @Override
    Optional<ProjetoDevFlow> findById(UUID id);

    List<ProjetoDevFlow> findAll();
}
