package br.com.concordia.apps.thesisflow.services.projeto.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

public record DependenciaPesquisaInput(
        UUID idPredecessora, UUID idSucessora, TipoDependencia tipo, Boolean obrigatoria) {}
