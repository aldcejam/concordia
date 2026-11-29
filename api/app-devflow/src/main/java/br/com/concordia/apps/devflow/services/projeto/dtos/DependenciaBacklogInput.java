package br.com.concordia.apps.devflow.services.projeto.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

public record DependenciaBacklogInput(
        UUID idPredecessora, UUID idSucessora, TipoDependencia tipo, Boolean obrigatoria) {}
