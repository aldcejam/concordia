package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaOutput;
import java.math.BigDecimal;
import java.util.UUID;

public record BlocoPesquisaResponse(
        UUID id, String codigo, String nome, String ementa, BigDecimal progressoConsolidado) {

    public static BlocoPesquisaResponse from(BlocoPesquisaOutput o) {
        return new BlocoPesquisaResponse(o.id(), o.codigo(), o.nome(), o.ementa(), o.progressoConsolidado());
    }
}
