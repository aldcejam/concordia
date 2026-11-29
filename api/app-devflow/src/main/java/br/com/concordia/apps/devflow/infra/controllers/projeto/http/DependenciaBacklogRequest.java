package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record DependenciaBacklogRequest(
        @NotNull UUID idPredecessora, @NotNull UUID idSucessora, TipoDependencia tipo, Boolean obrigatoria) {}
