package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.NotNull;

public record CriteriosAceiteRequest(@NotNull Boolean atendidos) {}
