package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.chronos.entities.hierarquia.valueobjects.StatusProjeto;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaOutput;
import java.math.BigDecimal;
import java.util.UUID;

public record ProjetoPesquisaResponse(
        UUID id,
        String titulo,
        StatusProjeto status,
        String autor,
        String orientador,
        String programa,
        int totalSecoes,
        BigDecimal totalMetaPaginas,
        BigDecimal totalPaginasValidadas,
        BigDecimal progresso) {

    public static ProjetoPesquisaResponse from(ProjetoPesquisaOutput o) {
        return new ProjetoPesquisaResponse(
                o.id(),
                o.titulo(),
                o.status(),
                o.autor(),
                o.orientador(),
                o.programa(),
                o.totalSecoes(),
                o.totalMetaPaginas(),
                o.totalPaginasValidadas(),
                o.progresso());
    }
}
