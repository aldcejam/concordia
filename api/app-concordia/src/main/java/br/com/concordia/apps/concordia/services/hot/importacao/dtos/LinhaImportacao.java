package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

import java.math.BigDecimal;

public record LinhaImportacao(
        int numeroLinha, String item, String codigo, String descricao, String unidade, BigDecimal quantidade) {

    public boolean isAgrupamento() {
        return codigo == null || codigo.isBlank();
    }
}
