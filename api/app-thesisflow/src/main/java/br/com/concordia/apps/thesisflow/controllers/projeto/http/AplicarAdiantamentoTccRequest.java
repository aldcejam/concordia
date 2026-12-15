package br.com.concordia.apps.thesisflow.controllers.projeto.http;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AplicarAdiantamentoTccRequest(
        @NotNull UUID capituloAtrasadoId, @NotNull UUID capituloAdiantadoId) {}
