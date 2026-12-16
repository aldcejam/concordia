package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;

public class ImportadorSumarioMarkdown extends ImportadorEstruturaTcc {

    private final String conteudoMarkdown;

    public ImportadorSumarioMarkdown(String conteudoMarkdown) {
        this.conteudoMarkdown = conteudoMarkdown;
    }

    @Override
    protected EstruturaTccImportada lerEstrutura() {
        return new SumarioMarkdownParser().ler(conteudoMarkdown);
    }
}
