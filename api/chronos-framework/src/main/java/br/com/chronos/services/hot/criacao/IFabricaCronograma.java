package br.com.chronos.services.hot.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;

/**
 * Abstract Factory (Hot Spot): contrato para instanciar o projeto, o agrupamento e a atividade concretos de cada
 * aplicação sobre o ChronosFramework.
 *
 * @param <TipoAgrupamento> agrupamento concreto da aplicação (ex.: AgrupamentoObra), devolvido já tipado ao chamador
 * @param <TipoDadosProjeto> dados de entrada para criar o projeto (ex.: ObraInput)
 * @param <TipoDadosAtividade> dados de entrada para criar a atividade (ex.: EtapaInput)
 */
public interface IFabricaCronograma<
        TipoProjeto extends Projeto,
        TipoAgrupamento extends Agrupamento,
        TipoAtividade extends Atividade,
        TipoDadosProjeto,
        TipoDadosAtividade> {
    TipoProjeto criarProjeto(TipoDadosProjeto dados);

    TipoAtividade criarAtividade(TipoProjeto projeto, TipoDadosAtividade dados);

    TipoAgrupamento criarGrupo(
            TipoProjeto projeto,
            String nome,
            @Nullable String codigo,
            @Nullable Agrupamento pai,
            @Nullable Double posicao);
}
