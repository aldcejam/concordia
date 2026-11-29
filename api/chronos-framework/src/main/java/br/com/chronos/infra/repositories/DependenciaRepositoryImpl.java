package br.com.chronos.infra.repositories;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.port.IDependenciaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class DependenciaRepositoryImpl implements IDependenciaRepository {

    private final ISpringDataDependenciaRepository repository;

    public DependenciaRepositoryImpl(ISpringDataDependenciaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Dependencia save(Dependencia dependencia) {
        return repository.save(dependencia);
    }

    @Override
    public List<Dependencia> findByProjetoId(UUID projetoId) {
        return repository.findByProjetoId(projetoId);
    }

    @Override
    public Optional<Dependencia> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public void delete(Dependencia dependencia) {
        repository.delete(dependencia);
    }
}
