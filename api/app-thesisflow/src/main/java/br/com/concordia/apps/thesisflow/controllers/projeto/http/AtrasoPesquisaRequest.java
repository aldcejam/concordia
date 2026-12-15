package br.com.concordia.apps.thesisflow.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

public record AtrasoPesquisaRequest(
        UUID capituloId,
        @NotBlank String motivo,
        @PositiveOrZero Integer diasAtraso) {}
