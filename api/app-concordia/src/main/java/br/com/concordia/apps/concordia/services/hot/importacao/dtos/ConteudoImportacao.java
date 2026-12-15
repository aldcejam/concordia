package br.com.concordia.apps.concordia.services.hot.importacao.dtos;

/**
 * O que um parser de importação devolve. É {@code sealed} para que o {@code ObraService} transforme cada tipo de
 * conteúdo no seu importador com um {@code switch} exaustivo: um formato novo sem importador não compila.
 */
public sealed interface ConteudoImportacao permits PlanilhaOrcamento, EapCsv {}
