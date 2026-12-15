package br.com.concordia.apps.devflow.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

public record AtrasoSprintRequest(
        UUID itemId,
        @NotBlank String motivo,
        @PositiveOrZero Integer diasAtraso) {}
