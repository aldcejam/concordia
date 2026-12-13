package br.com.concordia.apps.thesisflow.infra.repositories.projeto;

import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ISpringDataProjetoPesquisaRepository extends JpaRepository<ProjetoThesisFlow, UUID> {}
