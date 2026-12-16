package br.com.chronos.services.hot.reprogramacao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import java.util.List;

public interface IRegraRecomendacaoAdiantamento<TipoAtividade extends Atividade> {
    ResultadoRecomendacao recomendar(TipoAtividade atrasada, List<TipoAtividade> livres, ContextoAtraso ctx);
}
