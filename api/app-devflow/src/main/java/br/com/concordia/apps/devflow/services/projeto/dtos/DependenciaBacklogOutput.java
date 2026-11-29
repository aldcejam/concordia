package br.com.concordia.apps.devflow.services.projeto.dtos;

import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.util.UUID;

public record DependenciaBacklogOutput(
        UUID id,
        UUID idPredecessora,
        String predecessora,
        UUID idSucessora,
        String sucessora,
        TipoDependencia tipo,
        boolean obrigatoria) {}
