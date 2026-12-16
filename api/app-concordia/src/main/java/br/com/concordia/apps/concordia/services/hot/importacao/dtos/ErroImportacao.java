package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

public record ErroImportacao(Integer linha, String coluna, String mensagem) {
    public static ErroImportacao geral(String mensagem) {
        return new ErroImportacao(null, null, mensagem);
    }

    public static ErroImportacao naLinha(int linha, String coluna, String mensagem) {
        return new ErroImportacao(linha, coluna, mensagem);
    }
}
