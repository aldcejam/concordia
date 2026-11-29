package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoOutput;
import java.math.BigDecimal;
import java.util.UUID;

public record EpicoResponse(UUID id, String chave, String nome, String objetivo, BigDecimal progressoConsolidado) {

    public static EpicoResponse from(EpicoOutput o) {
        return new EpicoResponse(o.id(), o.chave(), o.nome(), o.objetivo(), o.progressoConsolidado());
    }
}
