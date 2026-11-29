package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UserStoryRequest(
        @NotBlank String chave,
        @NotBlank String titulo,
        String descricao,
        TipoItemBacklog tipo,
        @NotNull @Positive Integer storyPoints,
        @NotNull @PositiveOrZero Integer valorNegocio,
        String squad,
        String branch,
        @NotNull @Positive BigDecimal horasEstimadas,
        String criteriosAceite,
        OffsetDateTime inicio,
        @Positive Integer prazoEsperadoDias,
        UUID idEpico,
        @PositiveOrZero Double posicao) {}
