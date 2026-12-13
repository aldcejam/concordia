package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

public record DependenciaPesquisaOutput(
        UUID id,
        UUID idPredecessora,
        String predecessora,
        UUID idSucessora,
        String sucessora,
        TipoDependencia tipo,
        boolean obrigatoria) {}
