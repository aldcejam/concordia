package br.com.chronos.services.hot.reprogramacao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import java.util.List;

public interface IRegraRecomendacaoAdiantamento<A extends Atividade> {
    ResultadoRecomendacao recomendar(A atrasada, List<A> livres, ContextoAtraso ctx);
}
