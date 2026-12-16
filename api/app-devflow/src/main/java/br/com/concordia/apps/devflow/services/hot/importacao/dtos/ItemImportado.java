package br.com.concordia.apps.devflow.services.hot.importacao.dtos;

import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import java.math.BigDecimal;
import java.util.List;

public record ItemImportado(
        String chave,
        String titulo,
        String descricao,
        TipoItemBacklog tipo,
        Integer storyPoints,
        Integer valorNegocio,
        String squad,
        String branch,
        BigDecimal horasEstimadas,
        List<String> criteriosAceite,
        List<String> dependeDe) {}
