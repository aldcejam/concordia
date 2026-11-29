package br.com.chronos.services.hot.importacao;

import br.com.chronos.entities.hierarquia.Projeto;

/** Builder: passos fixos para montar um Projeto com sua árvore hierárquica a partir de uma fonte externa. */
public interface ICronogramaBuilder {
    void buildCabecalhoProjeto();

    void buildArvoreCronogramas();

    default void buildGrafoDependencias() {}

    Projeto getProjetoEstruturado();
}
