package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaOutput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CapituloPesquisaResponse(
        UUID id,
        String codigo,
        String titulo,
        TipoSecaoPesquisa tipo,
        NaturezaSecao natureza,
        UUID idBloco,
        BigDecimal metaQuantidade,
        String unidadeMedida,
        BigDecimal pesoEstimado,
        boolean requerComiteEtica,
        boolean requerCluster,
        boolean medidaEmPaginas,
        BigDecimal quantidadeExecutada,
        BigDecimal paginasValidadas,
        BigDecimal percentualAtual,
        BigDecimal peso,
        boolean bloqueada,
        List<String> bloqueadaPor) {

    public static CapituloPesquisaResponse from(CapituloPesquisaOutput o) {
        return new CapituloPesquisaResponse(
                o.id(),
                o.codigo(),
                o.titulo(),
                o.tipo(),
                o.natureza(),
                o.idBloco(),
                o.metaQuantidade(),
                o.unidadeMedida(),
                o.pesoEstimado(),
                o.requerComiteEtica(),
                o.requerCluster(),
                o.medidaEmPaginas(),
                o.quantidadeExecutada(),
                o.paginasValidadas(),
                o.percentualAtual(),
                o.peso(),
                !o.bloqueadaPor().isEmpty(),
                o.bloqueadaPor());
    }
}
