package br.com.concordia.apps.devflow.infra.repositories.projeto;

import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ISpringDataProjetoSoftwareRepository extends JpaRepository<ProjetoDevFlow, UUID> {}
