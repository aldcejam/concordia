package br.com.chronos.services.hot.reprogramacao.dtos;

import java.util.UUID;

public record ContextoAtraso(UUID atividadeAtrasadaId, String motivo, Integer diasAtraso) {}
