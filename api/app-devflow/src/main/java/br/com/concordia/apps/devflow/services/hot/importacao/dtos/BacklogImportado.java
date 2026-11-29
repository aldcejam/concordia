package br.com.concordia.apps.devflow.services.hot.importacao.dtos;

import java.util.List;

/** Backlog lido de uma fonte externa (JSON, Jira, GitHub Projects) antes de virar entidades. */
public record BacklogImportado(String nome, Integer velocityPontos, String repositorio, List<EpicoImportado> epicos) {}
