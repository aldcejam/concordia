package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

import java.math.BigDecimal;

public record SecaoPlanilha(int linha, String codigoEap, String nome, BigDecimal valorTotalInformado) {}
