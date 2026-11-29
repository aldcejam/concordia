package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import java.util.UUID;

public record SugestaoEtapaResponse(UUID etapaId, String codigoEap, String nome, String justificativa) {
    public static SugestaoEtapaResponse from(SugestaoAdiantamento sugestao) {
        return new SugestaoEtapaResponse(
                sugestao.atividadeId(), sugestao.codigo(), sugestao.nome(), sugestao.justificativa());
    }
}
