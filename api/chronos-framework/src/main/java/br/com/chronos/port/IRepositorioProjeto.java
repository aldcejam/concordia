package br.com.chronos.port;

import java.util.Optional;
import java.util.UUID;

import br.com.chronos.entities.hierarquia.Projeto;

public interface IRepositorioProjeto<P extends Projeto> {
    Optional<P> findById(UUID id);

    P save(P projeto);
}
