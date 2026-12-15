package br.com.concordia.apps.thesisflow.port;

import br.com.chronos.port.IRepositorioProjeto;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IProjetoPesquisaRepository extends IRepositorioProjeto<ProjetoThesisFlow> {

    @Override
    ProjetoThesisFlow save(ProjetoThesisFlow projeto);

    @Override
    Optional<ProjetoThesisFlow> findById(UUID id);

    @Override
    List<ProjetoThesisFlow> findAll();

    @Override
    boolean existsById(UUID id);

    @Override
    void deleteById(UUID id);
}
