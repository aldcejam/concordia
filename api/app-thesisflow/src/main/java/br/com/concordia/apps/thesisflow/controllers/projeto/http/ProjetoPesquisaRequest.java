package br.com.concordia.apps.thesisflow.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;

public record ProjetoPesquisaRequest(
        @NotBlank String titulo, String autor, @NotBlank String orientador, String programa) {}
