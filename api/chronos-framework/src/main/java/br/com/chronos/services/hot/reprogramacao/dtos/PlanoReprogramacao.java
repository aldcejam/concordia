package br.com.chronos.services.hot.reprogramacao.dtos;

import java.util.List;
import java.util.UUID;

import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;

public record PlanoReprogramacao(
        UUID atividadeAtrasadaId,
        String atividadeAtrasadaCodigo,
        String atividadeAtrasadaNome,
        String motivo,
        Integer diasAtraso,
        String parecer,
        List<SugestaoAdiantamento> sugestoes) {}
