package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import java.time.ZoneId;
import java.util.UUID;

public record ObraParcialRequest(String descricao, UnidadeFederativa uf, ZoneId fusoHorario, UUID idEmpresa) {}
