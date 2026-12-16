package br.com.chronos.port;

import br.com.chronos.entities.hierarquia.Projeto;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IRepositorioProjeto<TipoProjeto extends Projeto> {
    Optional<TipoProjeto> findById(UUID id);

    TipoProjeto save(TipoProjeto projeto);

    default List<TipoProjeto> findAll() {
        return List.of();
    }

    default boolean existsById(UUID id) {
        return findById(id).isPresent();
    }

    default void deleteById(UUID id) {
        throw new UnsupportedOperationException("Remoção de projeto não suportada por este repositório.");
    }
}
