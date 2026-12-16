package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import java.time.ZoneId;
import java.util.UUID;

public record DadosObraImportacao(String descricao, UnidadeFederativa uf, ZoneId fusoHorario, UUID idEmpresa) {}
