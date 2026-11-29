package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record EpicoRequest(
        @NotBlank String chave,
        @NotBlank String nome,
        String objetivo,
        @PositiveOrZero Double posicao) {}
