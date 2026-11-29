package br.com.concordia.apps.concordia.infra.repositories.empresa;

import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ISpringDataEmpresaRepository extends JpaRepository<Empresa, UUID> {}
