package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;

public class SumarioMarkdownTccBuilder extends EstruturaTccBuilder {

    private final String conteudoMarkdown;

    public SumarioMarkdownTccBuilder(String conteudoMarkdown) {
        this.conteudoMarkdown = conteudoMarkdown;
    }

    @Override
    protected EstruturaTccImportada lerEstrutura() {
        return new SumarioMarkdownParser().ler(conteudoMarkdown);
    }
}
