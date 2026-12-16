package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

public record VinculoEtapaOutput(
        UUID dependenciaId,
        UUID etapaId,
        String codigoEap,
        String nome,
        TipoDependencia tipo,
        int desfasamentoDias,
        boolean obrigatoria,
        boolean satisfeita) {}
