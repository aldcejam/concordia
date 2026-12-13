package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaOutput;
import java.util.UUID;

public record DependenciaPesquisaResponse(
        UUID id,
        UUID idPredecessora,
        String predecessora,
        UUID idSucessora,
        String sucessora,
        TipoDependencia tipo,
        boolean obrigatoria) {

    public static DependenciaPesquisaResponse from(DependenciaPesquisaOutput o) {
        return new DependenciaPesquisaResponse(
                o.id(),
                o.idPredecessora(),
                o.predecessora(),
                o.idSucessora(),
                o.sucessora(),
                o.tipo(),
                o.obrigatoria());
    }
}
