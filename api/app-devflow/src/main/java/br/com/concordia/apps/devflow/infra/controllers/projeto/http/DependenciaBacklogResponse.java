package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogOutput;
import java.util.UUID;

public record DependenciaBacklogResponse(
        UUID id,
        UUID idPredecessora,
        String predecessora,
        UUID idSucessora,
        String sucessora,
        TipoDependencia tipo,
        boolean obrigatoria) {

    public static DependenciaBacklogResponse from(DependenciaBacklogOutput o) {
        return new DependenciaBacklogResponse(
                o.id(),
                o.idPredecessora(),
                o.predecessora(),
                o.idSucessora(),
                o.sucessora(),
                o.tipo(),
                o.obrigatoria());
    }
}
