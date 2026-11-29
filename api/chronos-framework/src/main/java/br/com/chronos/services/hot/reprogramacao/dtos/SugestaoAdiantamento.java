package br.com.chronos.services.hot.reprogramacao.dtos;

import java.util.UUID;

public record SugestaoAdiantamento(UUID atividadeId, String codigo, String nome, String justificativa) {}
