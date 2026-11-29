package br.com.chronos.services.hot.importacao;

import br.com.chronos.entities.hierarquia.Projeto;

/** Builder Director: conduz a montagem do cronograma na ordem invariante. */
public class ImportadorCronogramaDirector {
    public Projeto construirCronograma(ICronogramaBuilder builder) {
        builder.buildCabecalhoProjeto();
        builder.buildArvoreCronogramas();
        builder.buildGrafoDependencias();
        return builder.getProjetoEstruturado();
    }
}
