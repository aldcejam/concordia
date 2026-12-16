package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

import java.math.BigDecimal;
import java.util.List;

public record PlanilhaOrcamento(
        String formato,
        String nomeObra,
        BigDecimal percentualBdi,
        List<SecaoPlanilha> secoes,
        List<ItemPlanilha> itens,
        List<ErroImportacao> erros)
        implements ConteudoImportacao {}
