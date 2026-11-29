package br.com.concordia.apps.devflow.services.projeto.dtos;

import java.util.UUID;

public record ImportacaoBacklogOutput(UUID projetoId, String descricao, int epicos, int itens, int dependencias) {}
