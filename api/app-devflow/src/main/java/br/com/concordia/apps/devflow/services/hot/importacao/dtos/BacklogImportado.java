package br.com.concordia.apps.devflow.services.hot.importacao.dtos;

import java.util.List;

public record BacklogImportado(String nome, Integer velocityPontos, String repositorio, List<EpicoImportado> epicos) {}
