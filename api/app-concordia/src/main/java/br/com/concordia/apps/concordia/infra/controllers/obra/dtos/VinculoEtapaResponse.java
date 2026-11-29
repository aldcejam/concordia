package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.concordia.apps.concordia.services.obra.dtos.VinculoEtapaOutput;
import java.util.UUID;

public record VinculoEtapaResponse(
        UUID dependenciaId,
        UUID etapaId,
        String codigoEap,
        String nome,
        TipoDependencia tipo,
        int desfasamentoDias,
        boolean obrigatoria,
        boolean satisfeita) {
    public static VinculoEtapaResponse from(VinculoEtapaOutput output) {
        return new VinculoEtapaResponse(
                output.dependenciaId(),
                output.etapaId(),
                output.codigoEap(),
                output.nome(),
                output.tipo(),
                output.desfasamentoDias(),
                output.obrigatoria(),
                output.satisfeita());
    }
}
