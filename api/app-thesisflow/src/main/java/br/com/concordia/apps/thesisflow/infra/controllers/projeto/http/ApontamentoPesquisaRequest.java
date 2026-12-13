package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ApontamentoPesquisaRequest(
        @NotNull @DecimalMin("0.00") BigDecimal quantidadeExecutada,
        String observacao,
        String motivoAtraso,
        @DecimalMin("0") Integer diasAtraso) {}
