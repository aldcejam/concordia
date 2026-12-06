package br.com.concordia.apps.concordia.services.hot.reprogramacao;

import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.port.IIaReprogramacaoClient;
import br.com.concordia.apps.concordia.port.dtos.EtapaCandidata;
import br.com.concordia.apps.concordia.port.dtos.RespostaIa;
import br.com.concordia.apps.concordia.port.dtos.SugestaoIaResultado;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** ConcreteStrategy (PV3): consulta a IA e, em fallback, prioriza as etapas livres de maior valor em R$. */
public class RecomendacaoCanteiroObra implements IRegraRecomendacaoAdiantamento<AtividadeObra> {

    private final IIaReprogramacaoClient iaClient;

    public RecomendacaoCanteiroObra(IIaReprogramacaoClient iaClient) {
        this.iaClient = iaClient;
    }

    @Override
    public List<SugestaoAdiantamento> ranquearCandidatas(
            AtividadeObra atrasada, List<AtividadeObra> livres, ContextoAtraso ctx) {
        return recomendar(atrasada, livres, ctx).sugestoes();
    }

    @Override
    public ResultadoRecomendacao recomendar(AtividadeObra atrasada, List<AtividadeObra> livres, ContextoAtraso ctx) {
        EtapaCandidata atrasadaCandidata = converterParaCandidata(atrasada);
        List<EtapaCandidata> candidatas =
                livres.stream().map(this::converterParaCandidata).toList();
        int diasAtraso = ctx.diasAtraso() == null ? 0 : ctx.diasAtraso();

        RespostaIa respostaIa = iaClient.sugerirAdiantamento(atrasadaCandidata, ctx.motivo(), diasAtraso, candidatas);

        if (respostaIa == null || !respostaIa.disponivel()) {
            respostaIa = priorizarMaiorValorRS(livres);
        }

        List<SugestaoAdiantamento> sugestoes = correlacionarSugestoes(respostaIa, livres);
        String parecer = definirParecerFinal(respostaIa, !sugestoes.isEmpty());
        return new ResultadoRecomendacao(parecer, sugestoes);
    }

    private RespostaIa priorizarMaiorValorRS(List<AtividadeObra> candidatas) {
        List<SugestaoIaResultado> sugestoes = candidatas.stream()
                .sorted(Comparator.<AtividadeObra, BigDecimal>comparing(item ->
                                item.getValorTotalOrcado() == null ? BigDecimal.ZERO : item.getValorTotalOrcado())
                        .reversed()
                        .thenComparing(AtividadeObra::getPosicao))
                .limit(3)
                .map(item -> new SugestaoIaResultado(
                        item.getId(),
                        "Etapa não iniciada, sem dependência cadastrada da etapa atrasada e sem predecessoras "
                                + "obrigatórias pendentes. Priorizada pelo valor no orçamento. Confirme a frente "
                                + "de trabalho, equipe e insumos antes de antecipar."))
                .toList();
        return new RespostaIa(
                "Análise local: IA indisponível. Candidatas selecionadas pelas dependências cadastradas e pelo "
                        + "peso no orçamento. A ausência de vínculos cadastrados não garante independência técnica; "
                        + "revise as dependências e a viabilidade de execução antes de aplicar.",
                sugestoes);
    }

    private List<SugestaoAdiantamento> correlacionarSugestoes(
            RespostaIa respostaIa, List<AtividadeObra> etapasDisponiveis) {
        if (respostaIa == null
                || respostaIa.sugestoes() == null
                || respostaIa.sugestoes().isEmpty()) {
            return List.of();
        }
        Map<UUID, AtividadeObra> mapaPorId = etapasDisponiveis.stream()
                .filter(item -> item.getId() != null)
                .collect(Collectors.toMap(
                        AtividadeObra::getId, Function.identity(), (existente, duplicado) -> existente));

        return respostaIa.sugestoes().stream()
                .map(sugestao -> montarSugestao(sugestao, mapaPorId.get(sugestao.etapaId())))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<SugestaoAdiantamento> montarSugestao(
            SugestaoIaResultado sugestao, AtividadeObra itemCorrespondente) {
        if (itemCorrespondente == null) {
            return Optional.empty();
        }
        return Optional.of(new SugestaoAdiantamento(
                itemCorrespondente.getId(),
                extrairCodigoEap(itemCorrespondente),
                itemCorrespondente.getNome(),
                sugestao.justificativa()));
    }

    private String definirParecerFinal(RespostaIa respostaIa, boolean possuiSugestoesValidas) {
        if (respostaIa != null
                && respostaIa.mensagem() != null
                && !respostaIa.mensagem().isBlank()) {
            return respostaIa.mensagem();
        }
        return possuiSugestoesValidas
                ? "Etapas com potencial para adiantamento identificadas com sucesso."
                : "A inteligência artificial analisou o cronograma e não conseguiu identificar etapas passíveis de adiantamento com segurança técnica para compensar este atraso.";
    }

    private EtapaCandidata converterParaCandidata(AtividadeObra item) {
        return new EtapaCandidata(item.getId(), extrairCodigoEap(item), item.getNome());
    }

    private String extrairCodigoEap(AtividadeObra item) {
        return item != null && item.getCodigo() != null ? item.getCodigo() : "";
    }
}
