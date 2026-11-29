package br.com.chronos.services.hot.reprogramacao;

import java.util.List;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;

/** Strategy (PV3): critério de priorização e recomendação de atividades candidatas ao adiantamento. */
public interface IRegraRecomendacaoAdiantamento<A extends Atividade> {
    List<SugestaoAdiantamento> ranquearCandidatas(A atrasada, List<A> livres, ContextoAtraso ctx);

    default ResultadoRecomendacao recomendar(A atrasada, List<A> livres, ContextoAtraso ctx) {
        var sugestoes = ranquearCandidatas(atrasada, livres, ctx);
        var parecer = !sugestoes.isEmpty()
                ? "Atividades com potencial para adiantamento identificadas com sucesso."
                : "Nenhuma atividade passível de adiantamento foi identificada para compensar este atraso.";
        return new ResultadoRecomendacao(parecer, sugestoes);
    }
}
