package br.com.concordia.apps.thesisflow.services.hot.reprogramacao;

import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import java.util.Comparator;
import java.util.List;

public class RecomendacaoFrenteTeorica implements IRegraRecomendacaoAdiantamento<AtividadeThesisFlow> {

    public static final int MAX_SUGESTOES = 2;

    private static final int FAIXA_FUNDAMENTACAO_SLR = 0;
    private static final int FAIXA_TEXTUAL = 1;
    private static final int FAIXA_ABNT_BIBTEX = 2;

    @Override
    public ResultadoRecomendacao recomendar(
            AtividadeThesisFlow atrasada, List<AtividadeThesisFlow> livres, ContextoAtraso ctx) {
        String gatilho = descreverGatilho(atrasada);
        List<SugestaoAdiantamento> sugestoes = livres.stream()
                .filter(AtividadeThesisFlow::isSecaoTeoricaIndependente)
                .filter(secao -> secao.quantidadeExecutadaAtual().signum() == 0)
                .sorted(Comparator.comparingInt(RecomendacaoFrenteTeorica::faixa)
                        .thenComparing(Comparator.comparing(AtividadeThesisFlow::getPesoEstimado)
                                .reversed())
                        .thenComparing(AtividadeThesisFlow::getPosicao))
                .limit(MAX_SUGESTOES)
                .map(secao -> new SugestaoAdiantamento(
                        secao.getId(),
                        secao.getCodigo(),
                        secao.getNome(),
                        "Não depende de %s nem de comitê ou cluster. Frente %s com meta de %s %s."
                                .formatted(
                                        atrasada.getCodigo(),
                                        rotuloFaixa(secao),
                                        secao.getMetaQuantidade()
                                                .stripTrailingZeros()
                                                .toPlainString(),
                                        secao.getUnidadeMedida().toLowerCase())))
                .toList();
        String parecer = sugestoes.isEmpty()
                ? "%s em %s e nenhuma frente teórica independente está livre para adiantar."
                        .formatted(gatilho, atrasada.getCodigo())
                : "%s em %s: %d frente(s) teórica(s) sem dependência dela, priorizando fundamentação e SLR antes de ABNT/BibTeX."
                        .formatted(gatilho, atrasada.getCodigo(), sugestoes.size());
        return new ResultadoRecomendacao(parecer, sugestoes);
    }

    private static int faixa(AtividadeThesisFlow secao) {
        if (secao.isFundamentacaoOuSlr()) {
            return FAIXA_FUNDAMENTACAO_SLR;
        }
        return secao.getTipo() == TipoSecaoPesquisa.FORMATACAO ? FAIXA_ABNT_BIBTEX : FAIXA_TEXTUAL;
    }

    private static String rotuloFaixa(AtividadeThesisFlow secao) {
        return switch (faixa(secao)) {
            case FAIXA_FUNDAMENTACAO_SLR -> secao.getNatureza() == NaturezaSecao.SLR ? "de SLR" : "de fundamentação";
            case FAIXA_ABNT_BIBTEX -> "de ABNT/BibTeX";
            default -> "textual";
        };
    }

    private static String descreverGatilho(AtividadeThesisFlow atrasada) {
        if (atrasada.isRequerComiteEtica()) {
            return "Atraso no comitê de ética";
        }
        if (atrasada.isRequerCluster() || atrasada.getNatureza() == NaturezaSecao.BENCHMARK_CLUSTER) {
            return "Atraso no benchmark do cluster";
        }
        return "Atraso";
    }
}
