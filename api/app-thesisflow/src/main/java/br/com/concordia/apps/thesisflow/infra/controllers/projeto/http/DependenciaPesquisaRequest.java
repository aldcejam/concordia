package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record DependenciaPesquisaRequest(
        @NotNull UUID idPredecessora, @NotNull UUID idSucessora, TipoDependencia tipo, Boolean obrigatoria) {}
