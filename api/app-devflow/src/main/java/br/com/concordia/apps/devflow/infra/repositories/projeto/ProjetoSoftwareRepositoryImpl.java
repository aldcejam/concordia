package br.com.concordia.apps.devflow.infra.repositories.projeto;

import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class ProjetoSoftwareRepositoryImpl implements IProjetoSoftwareRepository {

    private final ISpringDataProjetoSoftwareRepository repository;

    public ProjetoSoftwareRepositoryImpl(ISpringDataProjetoSoftwareRepository repository) {
        this.repository = repository;
    }

    @Override
    public ProjetoDevFlow save(ProjetoDevFlow projeto) {
        return repository.save(projeto);
    }

    @Override
    public Optional<ProjetoDevFlow> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public List<ProjetoDevFlow> findAll() {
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
