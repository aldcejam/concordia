package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record BlocoPesquisaRequest(
        @NotBlank String codigo,
        @NotBlank String nome,
        String ementa,
        @PositiveOrZero Double posicao) {}
