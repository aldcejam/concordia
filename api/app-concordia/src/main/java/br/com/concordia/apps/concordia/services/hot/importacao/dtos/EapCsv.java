package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

import java.util.List;

/** Conteúdo lido de uma EAP em CSV: as linhas, já validadas quanto ao formato, na ordem do arquivo. */
public record EapCsv(List<LinhaImportacao> linhas) implements ConteudoImportacao {}
