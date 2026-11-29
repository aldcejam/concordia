package br.com.concordia.apps.concordia.infra.clients.ia.payload;

import java.util.List;

public record SugestaoIaPayload(String mensagem, List<SugestaoIaItem> sugestoes) {}
