package br.com.concordia.apps.thesisflow.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;

public record SumarioMarkdownImportacaoRequest(@NotBlank String conteudo) {}
