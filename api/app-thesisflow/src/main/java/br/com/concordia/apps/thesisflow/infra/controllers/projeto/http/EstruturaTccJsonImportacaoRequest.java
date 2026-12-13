package br.com.concordia.apps.thesisflow.infra.controllers.projeto.http;

import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.BlocoTccImportado;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.SecaoTccImportada;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record EstruturaTccJsonImportacaoRequest(
        @NotBlank String titulo,
        String autor,
        @NotBlank String orientador,
        String programa,
        @NotEmpty List<@Valid BlocoJson> blocos) {

    public record BlocoJson(
            @NotBlank String codigo, @NotBlank String nome, String ementa, List<@Valid SecaoJson> secoes) {}

    public record SecaoJson(
            @NotBlank String codigo,
            @NotBlank String titulo,
            String descricao,
            TipoSecaoPesquisa tipo,
            NaturezaSecao natureza,
            @NotNull @Positive BigDecimal meta,
            String unidade,
            @Positive BigDecimal peso,
            Boolean comite,
            Boolean cluster,
            List<String> dependeDe) {}

    public EstruturaTccImportada toModelo() {
        return new EstruturaTccImportada(
                titulo,
                autor,
                orientador,
                programa,
                blocos.stream()
                        .map(b -> new BlocoTccImportado(
                                b.codigo(),
                                b.nome(),
                                b.ementa(),
                                b.secoes() == null
                                        ? List.of()
                                        : b.secoes().stream()
                                                .map(s -> new SecaoTccImportada(
                                                        s.codigo(),
                                                        s.titulo(),
                                                        s.descricao(),
                                                        s.tipo(),
                                                        s.natureza(),
                                                        s.meta(),
                                                        s.unidade(),
                                                        s.peso(),
                                                        Boolean.TRUE.equals(s.comite()),
                                                        Boolean.TRUE.equals(s.cluster()),
                                                        s.dependeDe()))
                                                .toList()))
                        .toList());
    }
}
