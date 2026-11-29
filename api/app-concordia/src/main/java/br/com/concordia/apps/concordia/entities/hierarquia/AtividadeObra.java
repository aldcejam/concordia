package br.com.concordia.apps.concordia.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "atividade_obra")
public class AtividadeObra extends Atividade {

    @Column(name = "banco_orcamento", length = 80)
    private String bancoOrcamento;

    @Column(name = "codigo_composicao", length = 80)
    private String codigoComposicao;

    @Column(name = "tipo_composicao", length = 160)
    private String tipoComposicao;

    @Column(name = "macroetapa", length = 255)
    private String macroetapa;

    @Column(name = "unidade_orcamento", length = 40)
    private String unidadeOrcamento;

    @Column(name = "quantidade_orcada", precision = 19, scale = 4)
    private BigDecimal quantidadeOrcada;

    @Column(name = "valor_unitario_orcado", precision = 19, scale = 4)
    private BigDecimal valorUnitarioOrcado;

    @Column(name = "valor_unitario_base", precision = 19, scale = 4)
    private BigDecimal valorUnitarioBase;

    @Column(name = "percentual_bdi", precision = 7, scale = 4)
    private BigDecimal percentualBdi;

    @Column(name = "valor_total_orcado", precision = 19, scale = 2)
    private BigDecimal valorTotalOrcado;

    public AtividadeObra(
            @NonNull Projeto projeto,
            @NonNull String nome,
            @NonNull String descricao,
            @Nullable Agrupamento pai,
            @Nullable Double posicao,
            @Nullable OffsetDateTime inicio,
            @Nullable Integer prazoEsperadoDias) {
        super(projeto, nome, descricao, pai, posicao, inicio, prazoEsperadoDias);
    }

    public void atualizarDadosOrcamento(
            @NonNull String nome,
            @Nullable String codigoEap,
            @Nullable String bancoOrcamento,
            @Nullable String codigoComposicao,
            @Nullable String tipoComposicao,
            @Nullable String macroetapa,
            @Nullable String unidadeOrcamento,
            @Nullable BigDecimal quantidadeOrcada,
            @Nullable BigDecimal valorUnitarioOrcado,
            @Nullable BigDecimal valorUnitarioBase,
            @Nullable BigDecimal percentualBdi,
            @Nullable BigDecimal valorTotalOrcado) {
        atualizarIdentificacao(nome, codigoEap);
        this.bancoOrcamento = bancoOrcamento;
        this.codigoComposicao = codigoComposicao;
        this.tipoComposicao = tipoComposicao;
        this.macroetapa = macroetapa;
        this.unidadeOrcamento = unidadeOrcamento;
        this.quantidadeOrcada = quantidadeOrcada;
        this.valorUnitarioOrcado = valorUnitarioOrcado;
        this.valorUnitarioBase = valorUnitarioBase;
        this.percentualBdi = percentualBdi;
        this.valorTotalOrcado = valorTotalOrcado;
    }

    @Override
    public void moverParaLogoApos(@Nullable Cronograma referencia, @NonNull Double novaPosicao) {
        super.moverParaLogoApos(referencia, novaPosicao);
        if (referencia instanceof AtividadeObra refSinapi && referencia.getPai() != null) {
            this.macroetapa = refSinapi.getMacroetapa();
        }
    }
}
