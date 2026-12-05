package br.com.concordia.apps.concordia.port;

import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ConteudoImportacao;
import java.io.InputStream;
import java.util.List;

/**
 * Porta única de leitura dos arquivos de importação de obra (a estratégia do Strategy). Cada adaptador declara as
 * extensões que lê; o {@code LeitorArquivoImportacao} escolhe o parser pelo nome do arquivo.
 */
public interface IImportacaoObraParser {
    /** Extensões aceitas, em minúsculas e com ponto (ex.: {@code ".csv"}). */
    List<String> extensoes();

    ConteudoImportacao ler(InputStream conteudo);
}
