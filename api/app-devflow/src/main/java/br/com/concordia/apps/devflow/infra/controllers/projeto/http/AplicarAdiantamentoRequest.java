package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AplicarAdiantamentoRequest(
        @NotNull UUID itemAtrasadoId, @NotNull UUID itemAdiantadoId) {}
