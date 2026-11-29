package br.com.concordia.apps.concordia.port.dtos;

import java.util.UUID;

/** Etapa enviada à IA (atrasada ou candidata). */
public record EtapaCandidata(UUID id, String codigoEap, String nome) {}
