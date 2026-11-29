package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import java.util.UUID;

public record ResultadoImportacao(UUID idObra, String descricaoObra, ResumoImportacao resumo) {}
