package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Total de horas consumidas no item até agora (não o incremento). */
public record ApontamentoHorasRequest(
        @NotNull @DecimalMin("0.00") BigDecimal horasConsumidas,
        String observacao,
        String motivoAtraso,
        @DecimalMin("0") Integer diasAtraso) {}
