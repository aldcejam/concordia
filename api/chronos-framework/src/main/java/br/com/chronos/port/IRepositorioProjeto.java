package br.com.chronos.port;

import br.com.chronos.entities.hierarquia.Projeto;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IRepositorioProjeto<P extends Projeto> {
    Optional<P> findById(UUID id);

    P save(P projeto);

    default List<P> findAll() {
        return List.of();
    }

    default boolean existsById(UUID id) {
        return findById(id).isPresent();
    }

    default void deleteById(UUID id) {
        throw new UnsupportedOperationException("Remoção de projeto não suportada por este repositório.");
    }
}
