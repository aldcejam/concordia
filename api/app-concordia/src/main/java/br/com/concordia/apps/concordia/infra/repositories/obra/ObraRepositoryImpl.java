package br.com.concordia.apps.concordia.infra.repositories.obra;

import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class ObraRepositoryImpl implements IObraRepository {

    private final ISpringDataObraRepository repository;

    public ObraRepositoryImpl(ISpringDataObraRepository repository) {
        this.repository = repository;
    }

    @Override
    public ProjetoObra save(ProjetoObra obra) {
        return repository.save(obra);
    }

    @Override
    public Optional<ProjetoObra> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public List<ProjetoObra> findAll() {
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
