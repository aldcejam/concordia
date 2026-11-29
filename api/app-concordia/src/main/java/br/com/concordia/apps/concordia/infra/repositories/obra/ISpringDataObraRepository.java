package br.com.concordia.apps.concordia.infra.repositories.obra;

import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ISpringDataObraRepository extends JpaRepository<ProjetoObra, UUID> {}
