package br.com.chronos.services.hot.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;

/**
 * Abstract Factory (Hot Spot): contrato para instanciar o projeto, o agrupamento e a atividade concretos de cada
 * aplicação sobre o ChronosFramework.
 *
 * @param <G> agrupamento concreto da aplicação (ex.: AgrupamentoObra), devolvido já tipado ao chamador
 * @param <DP> dados de entrada para criar o projeto (ex.: ObraInput)
 * @param <DA> dados de entrada para criar a atividade (ex.: EtapaInput)
 */
public interface IFabricaCronograma<P extends Projeto, G extends Agrupamento, A extends Atividade, DP, DA> {
    P criarProjeto(DP dados);

    A criarAtividade(P projeto, DA dados);

    G criarGrupo(P projeto, String nome, @Nullable String codigo, @Nullable Agrupamento pai, @Nullable Double posicao);
}
