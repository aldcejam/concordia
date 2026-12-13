package br.com.concordia.apps.thesisflow.services.hot.importacao.dtos;

import java.util.List;

public record BlocoTccImportado(String codigo, String nome, String ementa, List<SecaoTccImportada> secoes) {}
