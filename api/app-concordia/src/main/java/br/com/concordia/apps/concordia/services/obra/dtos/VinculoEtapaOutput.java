package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

/** Vínculo visto a partir de uma etapa: a outra ponta (predecessora ou sucessora) e se ele já está satisfeito. */
public record VinculoEtapaOutput(
        UUID dependenciaId,
        UUID etapaId,
        String codigoEap,
        String nome,
        TipoDependencia tipo,
        int desfasamentoDias,
        boolean obrigatoria,
        boolean satisfeita) {}
