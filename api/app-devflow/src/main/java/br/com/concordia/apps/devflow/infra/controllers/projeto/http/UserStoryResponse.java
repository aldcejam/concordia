package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryOutput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record UserStoryResponse(
        UUID id,
        String chave,
        String titulo,
        TipoItemBacklog tipo,
        UUID idEpico,
        Integer storyPoints,
        Integer valorNegocio,
        String squad,
        String branch,
        BigDecimal horasEstimadas,
        BigDecimal horasConsumidas,
        boolean criteriosAtendidos,
        BigDecimal percentualAtual,
        BigDecimal peso,
        boolean bloqueada,
        List<String> bloqueadaPor) {

    public static UserStoryResponse from(UserStoryOutput o) {
        return new UserStoryResponse(
                o.id(),
                o.chave(),
                o.titulo(),
                o.tipo(),
                o.idEpico(),
                o.storyPoints(),
                o.valorNegocio(),
                o.squad(),
                o.branch(),
                o.horasEstimadas(),
                o.horasConsumidas(),
                o.criteriosAtendidos(),
                o.percentualAtual(),
                o.peso(),
                !o.bloqueadaPor().isEmpty(),
                o.bloqueadaPor());
    }
}
