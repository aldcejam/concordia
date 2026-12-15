package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;

/** Importa a estrutura do TCC já recebida como JSON. */
public class ImportadorEstruturaTccJson extends ImportadorEstruturaTcc {

    private final EstruturaTccImportada estrutura;

    public ImportadorEstruturaTccJson(EstruturaTccImportada estrutura) {
        this.estrutura = estrutura;
    }

    @Override
    protected EstruturaTccImportada lerEstrutura() {
        return estrutura;
    }
}
