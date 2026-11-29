package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.concordia.apps.devflow.services.projeto.dtos.ImportacaoBacklogOutput;
import java.util.UUID;

public record ImportacaoBacklogResponse(UUID projetoId, String descricao, int epicos, int itens, int dependencias) {

    public static ImportacaoBacklogResponse from(ImportacaoBacklogOutput o) {
        return new ImportacaoBacklogResponse(o.projetoId(), o.descricao(), o.epicos(), o.itens(), o.dependencias());
    }
}
