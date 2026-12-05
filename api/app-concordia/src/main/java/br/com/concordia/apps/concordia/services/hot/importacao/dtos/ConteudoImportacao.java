package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

/**
 * O que um parser de importação devolve. É {@code sealed} para que o {@code ObraService} transforme cada tipo de
 * conteúdo no seu builder com um {@code switch} exaustivo: um formato novo sem builder não compila.
 */
public sealed interface ConteudoImportacao permits PlanilhaOrcamento, EapCsv {}
