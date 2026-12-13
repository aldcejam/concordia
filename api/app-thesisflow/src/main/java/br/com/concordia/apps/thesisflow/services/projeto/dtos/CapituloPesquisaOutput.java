package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CapituloPesquisaOutput(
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
        List<String> bloqueadaPor) {}
