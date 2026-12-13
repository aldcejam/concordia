package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import java.util.List;
import java.util.UUID;

public record ReprogramacaoTccResponse(
        UUID capituloAtrasadoId,
        String capituloAtrasadoCodigo,
        String capituloAtrasadoTitulo,
        String motivo,
        Integer diasAtraso,
        String parecer,
        List<SugestaoCapituloResponse> sugestoes) {

    public record SugestaoCapituloResponse(UUID capituloId, String codigo, String titulo, String justificativa) {}

    public static ReprogramacaoTccResponse from(PlanoReprogramacao p) {
        return new ReprogramacaoTccResponse(
                p.atividadeAtrasadaId(),
                p.atividadeAtrasadaCodigo(),
                p.atividadeAtrasadaNome(),
                p.motivo(),
                p.diasAtraso(),
                p.parecer(),
                p.sugestoes().stream()
                        .map(s ->
                                new SugestaoCapituloResponse(s.atividadeId(), s.codigo(), s.nome(), s.justificativa()))
                        .toList());
    }
}
