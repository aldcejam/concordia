package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.chronos.entities.hierarquia.valueobjects.StatusProjeto;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareOutput;
import java.math.BigDecimal;
import java.util.UUID;

public record ProjetoSoftwareResponse(
        UUID id,
        String descricao,
        StatusProjeto status,
        Integer velocityPontos,
        String repositorio,
        int totalStoryPoints,
        BigDecimal progresso) {

    public static ProjetoSoftwareResponse from(ProjetoSoftwareOutput o) {
        return new ProjetoSoftwareResponse(
                o.id(),
                o.descricao(),
                o.status(),
                o.velocityPontos(),
                o.repositorio(),
                o.totalStoryPoints(),
                o.progresso());
    }
}
