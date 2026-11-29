package br.com.concordia.apps.devflow.services.projeto.dtos;

import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UserStoryInput(
        String chave,
        String titulo,
        String descricao,
        TipoItemBacklog tipo,
        Integer storyPoints,
        Integer valorNegocio,
        String squad,
        String branch,
        BigDecimal horasEstimadas,
        String criteriosAceite,
        OffsetDateTime inicio,
        Integer prazoEsperadoDias,
        UUID idEpico,
        Double posicao) {}
