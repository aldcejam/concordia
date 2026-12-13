package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.concordia.apps.thesisflow.services.projeto.dtos.ImportacaoTccOutput;
import java.util.UUID;

public record ImportacaoTccResponse(UUID projetoId, String titulo, int blocos, int secoes, int dependencias) {

    public static ImportacaoTccResponse from(ImportacaoTccOutput o) {
        return new ImportacaoTccResponse(o.projetoId(), o.titulo(), o.blocos(), o.secoes(), o.dependencias());
    }
}
