package br.com.concordia.apps.concordia.infra.controllers.obra.dtos;

import br.com.chronos.entities.hierarquia.valueobjects.StatusProjeto;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import java.time.ZoneId;
import java.util.UUID;

public record ObraResponse(
        UUID id, String descricao, StatusProjeto status, UUID id_empresa, UnidadeFederativa uf, ZoneId fusoHorario) {}
