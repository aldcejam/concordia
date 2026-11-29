package br.com.concordia.apps.concordia.port.dtos;

import java.util.UUID;

/** Uma etapa sugerida pela IA, com a justificativa. */
public record SugestaoIaResultado(UUID etapaId, String justificativa) {}
