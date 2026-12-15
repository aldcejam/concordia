package br.com.chronos.services.hot.importacao.dtos;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import jakarta.annotation.Nullable;

/** Vínculo lido da fonte; quem o grava (e recusa duplicata e ciclo) é o GerenciadorCronograma. */
public record VinculoImportado(
        Atividade predecessora,
        Atividade sucessora,
        @Nullable TipoDependencia tipo,
        @Nullable Integer desfasamentoDias,
        @Nullable Boolean obrigatoria) {}
