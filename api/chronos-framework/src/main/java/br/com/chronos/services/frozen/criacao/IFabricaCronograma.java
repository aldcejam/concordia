package br.com.chronos.services.frozen.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;

/** Factory: ponto flexível para instanciar o projeto, o agrupamento e a atividade concretos da aplicação. */
public interface IFabricaCronograma<P extends Projeto, A extends Atividade> {
    P criarProjeto(Object dados);

    A criarAtividade(P projeto, Object dados);

    Agrupamento criarGrupo(
            P projeto, String nome, @Nullable String codigo, @Nullable Agrupamento pai, @Nullable Double posicao);
}
