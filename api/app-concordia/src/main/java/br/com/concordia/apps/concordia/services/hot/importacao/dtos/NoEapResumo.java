package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

import java.math.BigDecimal;
import java.util.List;

public record NoEapResumo(
        String codigoEap,
        String nome,
        boolean itemServico,
        String banco,
        String codigoComposicao,
        String unidade,
        BigDecimal quantidade,
        BigDecimal valorTotal,
        BigDecimal pesoPercentual,
        int quantidadeItens,
        List<NoEapResumo> filhos) {}
