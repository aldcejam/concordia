package br.com.concordia.apps.devflow.services.projeto.dtos;

import java.util.UUID;

public record AtrasoSprintInput(UUID itemId, String motivo, Integer diasAtraso) {}
