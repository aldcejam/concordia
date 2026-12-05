package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.concordia.apps.concordia.services.hot.importacao.dtos.LinhaImportacao;
import java.util.List;

public record ImportacaoObraInput(List<LinhaImportacao> linhas) {}
