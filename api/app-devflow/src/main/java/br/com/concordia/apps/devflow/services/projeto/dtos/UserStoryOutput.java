package br.com.concordia.apps.devflow.services.projeto.dtos;

import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record UserStoryOutput(
        UUID id,
        String chave,
        String titulo,
        TipoItemBacklog tipo,
        UUID idEpico,
        Integer storyPoints,
        Integer valorNegocio,
        String squad,
        String branch,
        BigDecimal horasEstimadas,
        BigDecimal horasConsumidas,
        boolean criteriosAtendidos,
        BigDecimal percentualAtual,
        BigDecimal peso,
        List<String> bloqueadaPor) {}
