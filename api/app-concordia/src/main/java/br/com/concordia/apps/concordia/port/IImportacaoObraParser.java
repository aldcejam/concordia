package br.com.concordia.apps.concordia.port;

import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ConteudoImportacao;
import java.io.InputStream;
import java.util.List;

public interface IImportacaoObraParser {
    List<String> extensoes();

    ConteudoImportacao ler(InputStream conteudo);
}
