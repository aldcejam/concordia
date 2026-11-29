package br.com.chronos.infra.repositories;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.chronos.entities.dependencia.Dependencia;

public interface ISpringDataDependenciaRepository extends JpaRepository<Dependencia, UUID> {
    @EntityGraph(attributePaths = {"predecessora", "sucessora"})
    List<Dependencia> findByProjetoId(UUID projetoId);
}
