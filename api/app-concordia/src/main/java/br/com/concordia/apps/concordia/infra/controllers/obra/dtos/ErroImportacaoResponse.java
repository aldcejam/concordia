package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ErroImportacao;

public record ErroImportacaoResponse(Integer linha, String coluna, String mensagem) {
    public static ErroImportacaoResponse from(ErroImportacao erro) {
        return new ErroImportacaoResponse(erro.linha(), erro.coluna(), erro.mensagem());
    }
}
