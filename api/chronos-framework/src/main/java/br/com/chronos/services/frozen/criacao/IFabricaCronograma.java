package br.com.chronos.services.frozen.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;

/**
 * Factory: ponto flexível para instanciar o projeto, o agrupamento e a atividade concretos da aplicação.
 *
 * @param <DP> dados de entrada para criar o projeto (ex.: ObraInput)
 * @param <DA> dados de entrada para criar a atividade (ex.: EtapaInput)
 */
public interface IFabricaCronograma<P extends Projeto, A extends Atividade, DP, DA> {
    P criarProjeto(DP dados);

    A criarAtividade(P projeto, DA dados);

    Agrupamento criarGrupo(
            P projeto, String nome, @Nullable String codigo, @Nullable Agrupamento pai, @Nullable Double posicao);
}
