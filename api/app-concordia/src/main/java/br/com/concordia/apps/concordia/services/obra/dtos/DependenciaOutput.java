package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DependenciaOutput(
        UUID id,
        EtapaResumo predecessora,
        EtapaResumo sucessora,
        TipoDependencia tipo,
        int desfasamentoDias,
        boolean obrigatoria,
        boolean satisfeita,
        OffsetDateTime criadaEm) {
    public record EtapaResumo(UUID id, String codigoEap, String nome) {}
}
