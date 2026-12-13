package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CapituloPesquisaInput(
        String codigo,
        String titulo,
        String descricao,
        TipoSecaoPesquisa tipo,
        NaturezaSecao natureza,
        BigDecimal metaQuantidade,
        String unidadeMedida,
        BigDecimal pesoEstimado,
        boolean requerComiteEtica,
        boolean requerCluster,
        OffsetDateTime inicio,
        Integer prazoEsperadoDias,
        UUID idBloco,
        Double posicao) {}
