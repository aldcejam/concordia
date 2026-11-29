package br.com.concordia.apps.concordia.infra.controllers.empresa.dtos;

import java.util.UUID;

public record EmpresaResponse(UUID id, String nome, String cnpj, String razaoSocial) {}
