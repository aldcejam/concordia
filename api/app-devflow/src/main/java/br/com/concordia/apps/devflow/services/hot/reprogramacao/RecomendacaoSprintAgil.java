package br.com.concordia.apps.devflow.services.hot.reprogramacao;

import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ConcreteStrategy (PV3) do DevFlow: quando um item atrasa, sugere itens livres (o núcleo já excluiu os que dependem
 * dele) na ordem de valor de negócio por story point, somando no máximo a velocity da sprint.
 */
public class RecomendacaoSprintAgil implements IRegraRecomendacaoAdiantamento<AtividadeDevFlow> {

    @Override
    public List<SugestaoAdiantamento> ranquearCandidatas(
            AtividadeDevFlow atrasada, List<AtividadeDevFlow> livres, ContextoAtraso ctx) {
        return recomendar(atrasada, livres, ctx).sugestoes();
    }

    @Override
    public ResultadoRecomendacao recomendar(
            AtividadeDevFlow atrasada, List<AtividadeDevFlow> livres, ContextoAtraso ctx) {
        int velocity = ((ProjetoDevFlow) atrasada.getProjeto()).getVelocityPontos();
        List<AtividadeDevFlow> ordenadas = livres.stream()
                .sorted(Comparator.comparing(AtividadeDevFlow::valorPorPonto)
                        .reversed()
                        .thenComparing(Comparator.comparing(AtividadeDevFlow::getValorNegocio)
                                .reversed())
                        .thenComparing(AtividadeDevFlow::getPosicao))
                .toList();
        List<SugestaoAdiantamento> sugestoes = new ArrayList<>();
        int usados = 0;
        for (AtividadeDevFlow item : ordenadas) {
            if (usados + item.getStoryPoints() > velocity) {
                continue;
            }
            usados += item.getStoryPoints();
            sugestoes.add(new SugestaoAdiantamento(
                    item.getId(),
                    item.getCodigo(),
                    item.getNome(),
                    "Não depende de %s. Valor %d em %d pontos (%s por ponto); cabe na velocity (%d de %d pontos)."
                            .formatted(
                                    atrasada.getCodigo(),
                                    item.getValorNegocio(),
                                    item.getStoryPoints(),
                                    item.valorPorPonto().toPlainString(),
                                    usados,
                                    velocity)));
        }
        String parecer = sugestoes.isEmpty()
                ? "Nenhum item livre cabe na velocity de %d pontos desta sprint.".formatted(velocity)
                : "%d item(ns) sem dependência de %s, priorizados por valor de negócio por story point, somando %d de %d pontos da velocity."
                        .formatted(sugestoes.size(), atrasada.getCodigo(), usados, velocity);
        return new ResultadoRecomendacao(parecer, sugestoes);
    }
}
