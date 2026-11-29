package br.com.concordia.apps.devflow.services.hot.importacao.dtos;

import java.util.List;

public record EpicoImportado(String chave, String nome, String objetivo, List<ItemImportado> itens) {}
