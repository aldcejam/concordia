package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import jakarta.validation.constraints.NotBlank;

public record SumarioMarkdownImportacaoRequest(@NotBlank String conteudo) {}
