package br.com.concordia.apps.concordia.services.obra.dtos;

import java.util.UUID;

public record SugestaoAtrasoInput(UUID etapaId, String motivo, Integer diasAtraso) {}
