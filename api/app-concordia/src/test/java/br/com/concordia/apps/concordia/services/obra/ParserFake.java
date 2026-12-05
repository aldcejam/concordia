package br.com.concordia.apps.concordia.services.obra;

import br.com.concordia.apps.concordia.port.IImportacaoObraParser;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ConteudoImportacao;
import java.io.InputStream;
import java.util.List;
import java.util.function.Function;

/** Parser de teste: aceita as extensões dadas e devolve o conteúdo que a função produzir. */
record ParserFake(List<String> extensoes, Function<InputStream, ConteudoImportacao> leitura)
        implements IImportacaoObraParser {
    @Override
    public ConteudoImportacao ler(InputStream conteudo) {
        return leitura.apply(conteudo);
    }
}
