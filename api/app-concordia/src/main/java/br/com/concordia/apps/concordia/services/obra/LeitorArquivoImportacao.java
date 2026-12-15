package br.com.concordia.apps.concordia.services.obra;

import br.com.concordia.apps.concordia.port.IImportacaoObraParser;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ConteudoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Contexto do Strategy de leitura: recebe todos os {@link IImportacaoObraParser} registrados e usa o que aceita a
 * extensão do arquivo. Para um formato novo basta um adaptador novo (e o seu importador); nada aqui muda.
 */
@Component
public class LeitorArquivoImportacao {
    private final List<IImportacaoObraParser> parsers;

    public LeitorArquivoImportacao(List<IImportacaoObraParser> parsers) {
        this.parsers = List.copyOf(parsers);
    }

    public ConteudoImportacao ler(ArquivoImportacao arquivo) {
        IImportacaoObraParser parser = parserPara(arquivo.nome())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Formato de arquivo não suportado: envie um arquivo %s.".formatted(extensoesAceitas())));
        try (InputStream conteudo = arquivo.conteudo()) {
            return parser.ler(conteudo);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler o arquivo enviado.", e);
        }
    }

    private Optional<IImportacaoObraParser> parserPara(String nome) {
        String minusculo = nome.toLowerCase(Locale.ROOT);
        return parsers.stream()
                .filter(parser -> parser.extensoes().stream().anyMatch(minusculo::endsWith))
                .findFirst();
    }

    private String extensoesAceitas() {
        List<String> extensoes =
                parsers.stream().flatMap(p -> p.extensoes().stream()).toList();
        if (extensoes.size() <= 1) {
            return String.join("", extensoes);
        }
        return String.join(", ", extensoes.subList(0, extensoes.size() - 1)) + " ou " + extensoes.getLast();
    }
}
