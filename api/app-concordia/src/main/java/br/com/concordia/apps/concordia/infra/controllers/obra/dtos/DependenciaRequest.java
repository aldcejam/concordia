package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record DependenciaRequest(
        @NotNull UUID predecessoraId,
        @NotNull UUID sucessoraId,
        TipoDependencia tipo,
        @Min(-365) @Max(365) Integer desfasamentoDias,
        Boolean obrigatoria) {}
