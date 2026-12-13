package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;

public class EstruturaTccJsonBuilder extends EstruturaTccBuilder {

    private final EstruturaTccImportada estrutura;

    public EstruturaTccJsonBuilder(EstruturaTccImportada estrutura) {
        this.estrutura = estrutura;
    }

    @Override
    protected EstruturaTccImportada lerEstrutura() {
        return estrutura;
    }
}
