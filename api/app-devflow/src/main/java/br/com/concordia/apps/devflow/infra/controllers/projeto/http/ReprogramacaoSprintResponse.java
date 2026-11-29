package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import java.util.List;
import java.util.UUID;

public record ReprogramacaoSprintResponse(
        UUID itemAtrasadoId,
        String itemAtrasadoChave,
        String itemAtrasadoTitulo,
        String motivo,
        Integer diasAtraso,
        String parecer,
        List<SugestaoItemResponse> sugestoes) {

    public record SugestaoItemResponse(UUID itemId, String chave, String titulo, String justificativa) {}

    public static ReprogramacaoSprintResponse from(PlanoReprogramacao p) {
        return new ReprogramacaoSprintResponse(
                p.atividadeAtrasadaId(),
                p.atividadeAtrasadaCodigo(),
                p.atividadeAtrasadaNome(),
                p.motivo(),
                p.diasAtraso(),
                p.parecer(),
                p.sugestoes().stream()
                        .map(s -> new SugestaoItemResponse(s.atividadeId(), s.codigo(), s.nome(), s.justificativa()))
                        .toList());
    }
}
