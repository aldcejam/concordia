package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import br.com.chronos.entities.hierarquia.valueobjects.StatusProjeto;
import java.math.BigDecimal;
import java.util.UUID;

public record ProjetoPesquisaOutput(
        UUID id,
        String titulo,
        StatusProjeto status,
        String autor,
        String orientador,
        String programa,
        int totalSecoes,
        BigDecimal totalMetaPaginas,
        BigDecimal totalPaginasValidadas,
        BigDecimal progresso) {}
