package br.com.concordia.apps.thesisflow.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "atividade_thesisflow")
public class AtividadeThesisFlow extends Atividade {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSecaoPesquisa tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NaturezaSecao natureza;

    @Column(name = "meta_quantidade", nullable = false, precision = 9, scale = 2)
    private BigDecimal metaQuantidade;

    @Column(name = "unidade_medida", nullable = false, length = 30)
    private String unidadeMedida;

    @Column(name = "peso_estimado", nullable = false, precision = 9, scale = 2)
    private BigDecimal pesoEstimado;

    @Column(name = "requer_comite_etica", nullable = false)
    private boolean requerComiteEtica;

    @Column(name = "requer_cluster", nullable = false)
    private boolean requerCluster;

    @Column(name = "paginas_validadas", nullable = false, precision = 9, scale = 2)
    private BigDecimal paginasValidadas = BigDecimal.ZERO;

    public AtividadeThesisFlow(
            @NonNull Projeto projeto,
            @NonNull String codigo,
            @NonNull String titulo,
            @Nullable String descricao,
            @Nullable Agrupamento bloco,
            @Nullable Double posicao,
            @Nullable OffsetDateTime inicio,
            @Nullable Integer prazoEsperadoDias,
            @NonNull TipoSecaoPesquisa tipo,
            @Nullable NaturezaSecao natureza,
            @NonNull BigDecimal metaQuantidade,
            @Nullable String unidadeMedida,
            @Nullable BigDecimal pesoEstimado,
            boolean requerComiteEtica,
            boolean requerCluster) {
        super(
                projeto,
                titulo,
                descricao == null || descricao.isBlank() ? titulo : descricao,
                bloco,
                posicao,
                inicio,
                prazoEsperadoDias);
        if (metaQuantidade.signum() <= 0) {
            throw new IllegalArgumentException("A meta de %s deve ser maior que zero.".formatted(codigo));
        }
        if (pesoEstimado != null && pesoEstimado.signum() <= 0) {
            throw new IllegalArgumentException("O peso estimado de %s deve ser maior que zero.".formatted(codigo));
        }
        atualizarIdentificacao(titulo, codigo);
        this.tipo = tipo;
        this.natureza = natureza == null ? tipo.naturezaPadrao() : natureza;
        this.metaQuantidade = metaQuantidade;
        this.unidadeMedida = resolverUnidade(codigo, tipo, unidadeMedida);
        this.pesoEstimado = pesoEstimado == null ? metaQuantidade : pesoEstimado;
        this.requerComiteEtica = requerComiteEtica;
        this.requerCluster = requerCluster;
    }

    private static String resolverUnidade(String codigo, TipoSecaoPesquisa tipo, @Nullable String unidade) {
        String informada =
                unidade == null || unidade.isBlank() ? null : unidade.trim().toUpperCase();
        if (tipo.medidaEmPaginas()) {
            if (informada != null && !informada.equals(TipoSecaoPesquisa.UNIDADE_PAGINAS)) {
                throw new IllegalArgumentException(
                        "%s é uma seção %s e é medida em páginas, não em %s.".formatted(codigo, tipo, informada));
            }
            return TipoSecaoPesquisa.UNIDADE_PAGINAS;
        }
        return informada == null ? TipoSecaoPesquisa.UNIDADE_PADRAO_EMPIRICA : informada;
    }

    public boolean isMedidaEmPaginas() {
        return tipo.medidaEmPaginas();
    }

    public BigDecimal quantidadeExecutadaAtual() {
        return getMedicoes().isEmpty()
                ? BigDecimal.ZERO
                : getMedicoes().get(getMedicoes().size() - 1).getQuantidadeExecutada();
    }

    public void registrarPaginasValidadas(@NonNull BigDecimal paginas) {
        if (!isMedidaEmPaginas()) {
            throw new IllegalArgumentException(
                    "%s é uma seção empírica: avança por unidades concluídas e não tem páginas a validar."
                            .formatted(getCodigo()));
        }
        if (paginas.signum() < 0) {
            throw new IllegalArgumentException("Páginas validadas não podem ser negativas.");
        }
        BigDecimal escritas = quantidadeExecutadaAtual();
        if (paginas.compareTo(escritas) > 0) {
            throw new IllegalArgumentException("O orientador não pode validar %s páginas em %s: só %s foram escritas."
                    .formatted(
                            paginas.stripTrailingZeros().toPlainString(),
                            getCodigo(),
                            escritas.stripTrailingZeros().toPlainString()));
        }
        this.paginasValidadas = paginas;
    }

    public boolean possuiRiscoExterno() {
        return requerComiteEtica || requerCluster;
    }

    public boolean isSecaoTeoricaIndependente() {
        return tipo != TipoSecaoPesquisa.EMPIRICA && !possuiRiscoExterno();
    }

    public boolean isFundamentacaoOuSlr() {
        return tipo == TipoSecaoPesquisa.TEXTUAL
                && (natureza == NaturezaSecao.FUNDAMENTACAO || natureza == NaturezaSecao.SLR);
    }
}
