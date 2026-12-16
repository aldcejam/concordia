package br.com.chronos.entities.hierarquia;

import br.com.chronos.entities.hierarquia.valueobjects.StatusProjeto;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import jakarta.annotation.Nullable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "projeto")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Projeto {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusProjeto status;

    @Column(name = "nivel_maximo_filhos")
    private Integer nivelMaximoFilhos;

    @OneToMany(mappedBy = "projeto", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Cronograma> cronogramas = new ArrayList<>();

    protected Projeto(@NonNull String descricao) {
        this(descricao, null);
    }

    protected Projeto(@NonNull String descricao, @Nullable Integer nivelMaximoFilhos) {
        this.descricao = descricao;
        this.status = StatusProjeto.EM_PLANEJAMENTO;
        this.nivelMaximoFilhos = nivelMaximoFilhos;
    }

    protected void atualizarDescricao(@NonNull String descricao) {
        this.descricao = descricao;
    }

    public void validarNivel(@NonNull Cronograma cronograma, @Nullable Agrupamento pai) {
        if (nivelMaximoFilhos != null && pai != null && pai.getNivel() + 1 > nivelMaximoFilhos) {
            throw new IllegalArgumentException(
                    "Profundidade máxima da hierarquia (%d) excedida.".formatted(nivelMaximoFilhos));
        }
    }

    public void adicionarCronograma(@NonNull Cronograma cronograma, @Nullable Agrupamento pai) {
        if (cronograma.getProjeto() != this) {
            throw new IllegalArgumentException("O cronograma pertence a outro projeto.");
        }
        validarNivel(cronograma, pai);
        if (pai != null) {
            pai.adicionar(cronograma);
        }
        if (!cronogramas.contains(cronograma)) {
            cronogramas.add(cronograma);
        }
    }

    public List<Atividade> listarAtividades() {
        return cronogramas.stream()
                .filter(Atividade.class::isInstance)
                .map(Atividade.class::cast)
                .sorted(Comparator.comparing(Cronograma::getPosicao))
                .toList();
    }

    public <TipoAtividade extends Atividade> BigDecimal calcularProgressoGlobal(
            @NonNull IRegraCalculoProgresso<TipoAtividade> regra) {
        List<Cronograma> raizes =
                cronogramas.stream().filter(c -> c.getPai() == null).toList();
        if (raizes.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal somaPesos = BigDecimal.ZERO;
        BigDecimal somaPonderada = BigDecimal.ZERO;
        for (Cronograma raiz : raizes) {
            BigDecimal peso = raiz.calcularPeso(regra);
            BigDecimal progresso = raiz.calcularProgresso(regra);
            if (peso != null && peso.signum() > 0) {
                somaPesos = somaPesos.add(peso);
                somaPonderada = somaPonderada.add(progresso.multiply(peso));
            }
        }
        if (somaPesos.signum() > 0) {
            return somaPonderada.divide(somaPesos, 4, RoundingMode.HALF_UP);
        }
        BigDecimal somaSimples =
                raizes.stream().map(c -> c.calcularProgresso(regra)).reduce(BigDecimal.ZERO, BigDecimal::add);
        return somaSimples.divide(BigDecimal.valueOf(raizes.size()), 4, RoundingMode.HALF_UP);
    }
}
