package br.com.chronos.entities.hierarquia;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.hierarquia.valueobjects.CpmInfo;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import jakarta.annotation.Nullable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "atividade")
public abstract class Atividade extends Cronograma {

    @Column(nullable = false, length = 2000)
    private String descricao;

    private OffsetDateTime inicio;

    private OffsetDateTime fim;

    @Column(name = "prazo_esperado_dias")
    private Integer prazoEsperadoDias;

    @Embedded
    private CpmInfo cpm = new CpmInfo();

    @OneToMany(mappedBy = "atividade", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("registradaEm ASC")
    private List<Medicao> medicoes = new ArrayList<>();

    protected Atividade(
            @NonNull Projeto projeto,
            @NonNull String nome,
            @NonNull String descricao,
            @Nullable Agrupamento pai,
            @Nullable Double posicao,
            @Nullable OffsetDateTime inicio,
            @Nullable Integer prazoEsperadoDias) {
        super(projeto, nome, pai, posicao);
        this.descricao = descricao;
        this.inicio = inicio;
        this.prazoEsperadoDias = prazoEsperadoDias;
    }

    public BigDecimal obterPercentualAtual() {
        return medicoes.isEmpty()
                ? BigDecimal.ZERO
                : medicoes.get(medicoes.size() - 1).getPercentualExecutado();
    }

    public BigDecimal obterQuantidadeAtual() {
        return medicoes.isEmpty()
                ? BigDecimal.ZERO
                : medicoes.get(medicoes.size() - 1).getQuantidadeExecutada();
    }

    public boolean estaIniciada() {
        return indicaExecucao(obterPercentualAtual(), obterQuantidadeAtual());
    }

    public static boolean indicaExecucao(
            @Nullable BigDecimal percentualExecutado, @Nullable BigDecimal quantidadeExecutada) {
        return (percentualExecutado != null && percentualExecutado.signum() > 0)
                || (quantidadeExecutada != null && quantidadeExecutada.signum() > 0);
    }

    public Medicao registrarMedicao(
            @NonNull BigDecimal percentualExecutado,
            @NonNull BigDecimal quantidadeExecutada,
            String observacao,
            String motivoAtraso,
            Integer diasAtraso) {
        Medicao medicao =
                new Medicao(this, percentualExecutado, quantidadeExecutada, observacao, motivoAtraso, diasAtraso);
        medicoes.add(medicao);
        return medicao;
    }

    public boolean estaAtrasada(@NonNull OffsetDateTime referencia) {
        if (obterPercentualAtual().compareTo(BigDecimal.valueOf(100)) >= 0) {
            return false;
        }
        if (!medicoes.isEmpty()) {
            Medicao ultima = medicoes.get(medicoes.size() - 1);
            if (ultima.getDiasAtraso() != null && ultima.getDiasAtraso() > 0) {
                return true;
            }
        }
        OffsetDateTime limite = prazoFinal();
        return limite != null && referencia.isAfter(limite);
    }

    @Nullable
    public OffsetDateTime prazoFinal() {
        if (fim != null) {
            return fim;
        }
        return inicio != null && prazoEsperadoDias != null ? inicio.plusDays(prazoEsperadoDias) : null;
    }

    @Nullable
    public BigDecimal fracaoDoPrazoDecorrida(@NonNull OffsetDateTime referencia) {
        OffsetDateTime limite = prazoFinal();
        if (inicio == null || limite == null || !limite.isAfter(inicio)) {
            return null;
        }
        long total = Duration.between(inicio, limite).toMinutes();
        long decorrido = Math.clamp(Duration.between(inicio, referencia).toMinutes(), 0L, total);
        return BigDecimal.valueOf(decorrido).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }

    public int diasAlemDoPrazo(@NonNull OffsetDateTime referencia) {
        OffsetDateTime limite = prazoFinal();
        if (limite == null || !referencia.isAfter(limite)) {
            return 0;
        }
        return (int) Math.max(1, Duration.between(limite, referencia).toDays());
    }

    @Override
    public <TipoAtividade extends Atividade> BigDecimal calcularProgresso(IRegraCalculoProgresso<TipoAtividade> regra) {
        return obterPercentualAtual();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <TipoAtividade extends Atividade> BigDecimal calcularPeso(IRegraCalculoProgresso<TipoAtividade> regra) {
        BigDecimal peso = regra.calcularPeso((TipoAtividade) this, getProjeto());
        return peso == null ? BigDecimal.ZERO : peso;
    }
}
