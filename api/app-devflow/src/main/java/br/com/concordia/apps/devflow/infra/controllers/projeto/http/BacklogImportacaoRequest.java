package br.com.concordia.apps.devflow.infra.controllers.projeto.http;

import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.EpicoImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.ItemImportado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

/** Backlog em JSON, no formato exportado do Jira/GitHub Projects simplificado. */
public record BacklogImportacaoRequest(
        @NotBlank String nome,
        @NotNull @Positive Integer velocityPontos,
        String repositorio,
        @NotEmpty List<@Valid EpicoJson> epicos) {

    public record EpicoJson(
            @NotBlank String chave, @NotBlank String nome, String objetivo, List<@Valid ItemJson> itens) {}

    public record ItemJson(
            @NotBlank String chave,
            @NotBlank String titulo,
            String descricao,
            TipoItemBacklog tipo,
            @NotNull Integer storyPoints,
            Integer valorNegocio,
            String squad,
            String branch,
            @NotNull @Positive BigDecimal horasEstimadas,
            List<String> criteriosAceite,
            List<String> dependeDe) {}

    public BacklogImportado toModelo() {
        return new BacklogImportado(
                nome,
                velocityPontos,
                repositorio,
                epicos.stream()
                        .map(e -> new EpicoImportado(
                                e.chave(),
                                e.nome(),
                                e.objetivo(),
                                e.itens() == null
                                        ? List.of()
                                        : e.itens().stream()
                                                .map(i -> new ItemImportado(
                                                        i.chave(),
                                                        i.titulo(),
                                                        i.descricao(),
                                                        i.tipo(),
                                                        i.storyPoints(),
                                                        i.valorNegocio(),
                                                        i.squad(),
                                                        i.branch(),
                                                        i.horasEstimadas(),
                                                        i.criteriosAceite(),
                                                        i.dependeDe()))
                                                .toList()))
                        .toList());
    }
}
