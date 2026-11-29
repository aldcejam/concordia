package br.com.chronos.services.hot.reprogramacao.dtos;

import java.util.List;

/** Contrato do hot spot PV3: parecer textual e atividades sugeridas para adiantamento. */
public record ResultadoRecomendacao(String parecer, List<SugestaoAdiantamento> sugestoes) {}
