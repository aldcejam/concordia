package br.com.chronos.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.chronos.entities.dependencia.Dependencia;

public interface IDependenciaRepository {
    Dependencia save(Dependencia dependencia);

    List<Dependencia> findByProjetoId(UUID projetoId);

    Optional<Dependencia> findById(UUID id);

    void delete(Dependencia dependencia);
}
