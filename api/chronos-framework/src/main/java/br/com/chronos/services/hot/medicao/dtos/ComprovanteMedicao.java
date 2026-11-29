package br.com.chronos.services.hot.medicao.dtos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ComprovanteMedicao(
        UUID medicaoId,
        UUID atividadeId,
        BigDecimal percentualExecutado,
        BigDecimal quantidadeExecutada,
        OffsetDateTime registradaEm,
        boolean atrasada) {}
