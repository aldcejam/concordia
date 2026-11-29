package br.com.concordia.apps.concordia.services.obra.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

public record DependenciaInput(
        UUID predecessoraId, UUID sucessoraId, TipoDependencia tipo, Integer desfasamentoDias, Boolean obrigatoria) {}
