package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record BlocoPesquisaOutput(
        UUID id, String codigo, String nome, String ementa, BigDecimal progressoConsolidado) {}
