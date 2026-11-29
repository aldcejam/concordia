package br.com.concordia.apps.devflow.services.projeto.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record EpicoOutput(UUID id, String chave, String nome, String objetivo, BigDecimal progressoConsolidado) {}
