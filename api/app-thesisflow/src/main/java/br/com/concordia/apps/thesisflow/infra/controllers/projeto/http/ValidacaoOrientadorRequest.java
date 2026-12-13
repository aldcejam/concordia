package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ValidacaoOrientadorRequest(
        @NotNull @DecimalMin("0.00") BigDecimal paginasValidadas, String observacao) {}
