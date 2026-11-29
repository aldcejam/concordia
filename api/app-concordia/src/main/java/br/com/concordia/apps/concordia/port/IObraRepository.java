package br.com.concordia.apps.concordia.port;

import br.com.chronos.port.IRepositorioProjeto;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IObraRepository extends IRepositorioProjeto<ProjetoObra> {
    @Override
    ProjetoObra save(ProjetoObra obra);

    @Override
    Optional<ProjetoObra> findById(UUID id);

    List<ProjetoObra> findAll();

    boolean existsById(UUID id);

    void deleteById(UUID id);
}
