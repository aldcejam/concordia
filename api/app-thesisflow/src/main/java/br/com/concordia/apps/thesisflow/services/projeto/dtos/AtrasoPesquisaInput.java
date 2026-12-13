package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import java.util.UUID;

public record AtrasoPesquisaInput(UUID capituloId, String motivo, Integer diasAtraso) {}
