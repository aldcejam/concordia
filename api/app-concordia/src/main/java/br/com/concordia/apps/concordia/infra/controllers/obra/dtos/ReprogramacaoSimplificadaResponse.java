package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import java.util.List;
import java.util.UUID;

public record ReprogramacaoSimplificadaResponse(
        UUID etapaAtrasadaId,
        String etapaAtrasadaCodigo,
        String etapaAtrasadaNome,
        String motivo,
        Integer diasAtraso,
        String mensagem,
        List<SugestaoEtapaResponse> sugestoes) {
    public static ReprogramacaoSimplificadaResponse from(PlanoReprogramacao plano) {
        return new ReprogramacaoSimplificadaResponse(
                plano.atividadeAtrasadaId(),
                plano.atividadeAtrasadaCodigo(),
                plano.atividadeAtrasadaNome(),
                plano.motivo(),
                plano.diasAtraso(),
                plano.parecer(),
                plano.sugestoes().stream().map(SugestaoEtapaResponse::from).toList());
    }
}
