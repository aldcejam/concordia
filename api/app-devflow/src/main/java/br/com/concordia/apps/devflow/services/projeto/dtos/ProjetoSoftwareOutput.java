package br.com.concordia.apps.devflow.services.projeto.dtos;

import br.com.chronos.entities.hierarquia.valueobjects.StatusProjeto;
import java.math.BigDecimal;
import java.util.UUID;

public record ProjetoSoftwareOutput(
        UUID id,
        String descricao,
        StatusProjeto status,
        Integer velocityPontos,
        String repositorio,
        int totalStoryPoints,
        BigDecimal progresso) {}
