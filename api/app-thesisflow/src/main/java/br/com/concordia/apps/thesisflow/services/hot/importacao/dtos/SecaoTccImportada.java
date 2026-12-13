package br.com.concordia.apps.thesisflow.services.hot.importacao.dtos;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import java.math.BigDecimal;
import java.util.List;

public record SecaoTccImportada(
        String codigo,
        String titulo,
        String descricao,
        TipoSecaoPesquisa tipo,
        NaturezaSecao natureza,
        BigDecimal meta,
        String unidade,
        BigDecimal peso,
        boolean comite,
        boolean cluster,
        List<String> dependeDe) {}
