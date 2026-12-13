package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import java.util.UUID;

public record ImportacaoTccOutput(UUID projetoId, String titulo, int blocos, int secoes, int dependencias) {}
