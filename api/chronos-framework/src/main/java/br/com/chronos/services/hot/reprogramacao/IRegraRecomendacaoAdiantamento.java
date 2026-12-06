package br.com.chronos.services.hot.reprogramacao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import java.util.List;

/** Strategy (PV3): critério de priorização e recomendação de atividades candidatas ao adiantamento. */
public interface IRegraRecomendacaoAdiantamento<A extends Atividade> {
    List<SugestaoAdiantamento> ranquearCandidatas(A atrasada, List<A> livres, ContextoAtraso ctx);

    default ResultadoRecomendacao recomendar(A atrasada, List<A> livres, ContextoAtraso ctx) {
        List<SugestaoAdiantamento> sugestoes = ranquearCandidatas(atrasada, livres, ctx);
        String parecer = !sugestoes.isEmpty()
                ? "Atividades com potencial para adiantamento identificadas com sucesso."
                : "Nenhuma atividade passível de adiantamento foi identificada para compensar este atraso.";
        return new ResultadoRecomendacao(parecer, sugestoes);
    }
}
