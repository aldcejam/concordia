package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import java.util.UUID;

public record ImportacaoObraResponse(UUID idObra, int itensEapCriados) {}
