package br.com.chronos.entities.hierarquia;

import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import jakarta.annotation.Nullable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "agrupamento")
public abstract class Agrupamento extends Cronograma {

    @OneToMany(mappedBy = "pai", cascade = CascadeType.ALL)
    private List<Cronograma> filhos = new ArrayList<>();

    @Column(name = "progresso_consolidado", precision = 7, scale = 4)
    private BigDecimal progressoConsolidado = BigDecimal.ZERO;

    protected Agrupamento(
            @NonNull Projeto projeto,
            @NonNull String nome,
            @Nullable String codigo,
            @Nullable Agrupamento pai,
            @Nullable Double posicao) {
        super(projeto, nome, pai, posicao);
        atualizarIdentificacao(nome, codigo);
    }

    public void adicionar(@NonNull Cronograma filho) {
        if (filho == this) {
            throw new IllegalArgumentException("Um grupo não pode conter a si mesmo.");
        }
        if (filho.getPai() != null && filho.getPai() != this) {
            filho.getPai().getFilhos().remove(filho);
        }
        filho.definirPai(this);
        if (!filhos.contains(filho)) {
            filhos.add(filho);
        }
    }

    public void remover(@NonNull Cronograma filho) {
        if (filhos.remove(filho)) {
            filho.definirPai(null);
        }
    }

    @Override
    public <TipoAtividade extends Atividade> BigDecimal calcularPeso(IRegraCalculoProgresso<TipoAtividade> regra) {
        return filhos.stream()
                .map(f -> f.calcularPeso(regra))
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public <TipoAtividade extends Atividade> BigDecimal calcularProgresso(IRegraCalculoProgresso<TipoAtividade> regra) {
        if (filhos.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal somaPesos = BigDecimal.ZERO;
        BigDecimal somaPonderada = BigDecimal.ZERO;
        for (Cronograma filho : filhos) {
            BigDecimal pesoFilho = filho.calcularPeso(regra);
            BigDecimal progressoFilho = filho.calcularProgresso(regra);
            if (pesoFilho != null && pesoFilho.signum() > 0) {
                somaPesos = somaPesos.add(pesoFilho);
                somaPonderada = somaPonderada.add(progressoFilho.multiply(pesoFilho));
            }
        }
        if (somaPesos.signum() > 0) {
            return somaPonderada.divide(somaPesos, 4, RoundingMode.HALF_UP);
        }
        BigDecimal somaSimples =
                filhos.stream().map(f -> f.calcularProgresso(regra)).reduce(BigDecimal.ZERO, BigDecimal::add);
        return somaSimples.divide(BigDecimal.valueOf(filhos.size()), 4, RoundingMode.HALF_UP);
    }

    @Override
    public <TipoAtividade extends Atividade> void propagarAvanco(IRegraCalculoProgresso<TipoAtividade> regra) {
        this.progressoConsolidado = calcularProgresso(regra);
        super.propagarAvanco(regra);
    }
}
