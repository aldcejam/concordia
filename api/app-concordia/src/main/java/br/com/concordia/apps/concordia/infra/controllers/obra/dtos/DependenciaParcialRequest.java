package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record DependenciaParcialRequest(
        TipoDependencia tipo, @Min(-365) @Max(365) Integer desfasamentoDias, Boolean obrigatoria) {}
