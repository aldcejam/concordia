package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

import java.util.List;

public record EapCsv(List<LinhaImportacao> linhas) implements ConteudoImportacao {}
