package br.com.concordia.apps.thesisflow.infra.repositories.projeto;

import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class ProjetoPesquisaRepositoryImpl implements IProjetoPesquisaRepository {

    private final ISpringDataProjetoPesquisaRepository repository;

    public ProjetoPesquisaRepositoryImpl(ISpringDataProjetoPesquisaRepository repository) {
        this.repository = repository;
    }

    @Override
    public ProjetoThesisFlow save(ProjetoThesisFlow projeto) {
        return repository.save(projeto);
    }

    @Override
    public Optional<ProjetoThesisFlow> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public List<ProjetoThesisFlow> findAll() {
        return repository.findAll();
    }

    @Override
    public boolean existsById(UUID id) {
        return repository.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }
}
