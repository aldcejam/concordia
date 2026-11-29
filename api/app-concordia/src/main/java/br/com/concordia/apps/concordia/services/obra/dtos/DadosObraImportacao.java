package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import java.time.ZoneId;
import java.util.UUID;

/** Dados da obra informados pelo usuário no momento da importação. {@code descricao} nula usa o nome da planilha. */
public record DadosObraImportacao(String descricao, UnidadeFederativa uf, ZoneId fusoHorario, UUID idEmpresa) {}
