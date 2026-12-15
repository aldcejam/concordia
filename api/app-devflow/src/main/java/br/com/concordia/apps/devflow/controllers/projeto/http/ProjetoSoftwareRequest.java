package br.com.concordia.apps.devflow.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProjetoSoftwareRequest(
        @NotBlank String descricao, @NotNull @Positive Integer velocityPontos, String repositorio) {}
