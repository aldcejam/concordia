package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CapituloPesquisaRequest(
        @NotBlank String codigo,
        @NotBlank String titulo,
        String descricao,
        TipoSecaoPesquisa tipo,
        NaturezaSecao natureza,
        @NotNull @Positive BigDecimal metaQuantidade,
        String unidadeMedida,
        @Positive BigDecimal pesoEstimado,
        Boolean requerComiteEtica,
        Boolean requerCluster,
        OffsetDateTime inicio,
        @Positive Integer prazoEsperadoDias,
        UUID idBloco,
        @PositiveOrZero Double posicao) {}
