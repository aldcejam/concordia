package br.com.concordia.apps.concordia.services.empresa.dtos;

import java.util.UUID;

public record EmpresaOutput(UUID id, String nome, String cnpj, String razaoSocial) {}
