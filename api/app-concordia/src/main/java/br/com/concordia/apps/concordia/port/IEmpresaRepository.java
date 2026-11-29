package br.com.concordia.apps.concordia.port;

import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IEmpresaRepository {
    Empresa save(Empresa empresa);

    Optional<Empresa> findById(UUID id);

    List<Empresa> findAll();

    boolean existsById(UUID id);

    void deleteById(UUID id);
}
