package br.com.concordia.apps.devflow.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

/** PV1 do DevFlow: história ou tarefa do backlog, medida em horas e ponderada por story points. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "atividade_devflow")
public class AtividadeDevFlow extends Atividade {

    public static final Set<Integer> FIBONACCI = Set.of(1, 2, 3, 5, 8, 13, 21);

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoItemBacklog tipo;

    @Column(name = "story_points", nullable = false)
    private Integer storyPoints;

    @Column(name = "valor_negocio", nullable = false)
    private Integer valorNegocio;

    @Column(length = 80)
    private String squad;

    @Column(length = 255)
    private String branch;

    @Column(name = "horas_estimadas", nullable = false, precision = 9, scale = 2)
    private BigDecimal horasEstimadas;

    @Column(name = "criterios_aceite", length = 4000)
    private String criteriosAceite;

    @Column(name = "criterios_atendidos", nullable = false)
    private boolean criteriosAtendidos;

    public AtividadeDevFlow(
            @NonNull Projeto projeto,
            @NonNull String chave,
            @NonNull String titulo,
            @Nullable String descricao,
            @Nullable Agrupamento epico,
            @Nullable Double posicao,
            @Nullable OffsetDateTime inicio,
            @Nullable Integer prazoEsperadoDias,
            @NonNull TipoItemBacklog tipo,
            @NonNull Integer storyPoints,
            @NonNull Integer valorNegocio,
            @Nullable String squad,
            @Nullable String branch,
            @NonNull BigDecimal horasEstimadas,
            @Nullable String criteriosAceite) {
        super(
                projeto,
                titulo,
                descricao == null || descricao.isBlank() ? titulo : descricao,
                epico,
                posicao,
                inicio,
                prazoEsperadoDias);
        if (!FIBONACCI.contains(storyPoints)) {
            throw new IllegalArgumentException(
                    "Story points de %s devem seguir Fibonacci (1, 2, 3, 5, 8, 13, 21).".formatted(chave));
        }
        if (valorNegocio < 0) {
            throw new IllegalArgumentException("Valor de negócio de %s não pode ser negativo.".formatted(chave));
        }
        if (horasEstimadas.signum() <= 0) {
            throw new IllegalArgumentException("Horas estimadas de %s devem ser maiores que zero.".formatted(chave));
        }
        atualizarIdentificacao(titulo, chave);
        this.tipo = tipo;
        this.storyPoints = storyPoints;
        this.valorNegocio = valorNegocio;
        this.squad = squad;
        this.branch = branch;
        this.horasEstimadas = horasEstimadas;
        this.criteriosAceite = criteriosAceite;
    }

    public void marcarCriterios(boolean atendidos) {
        this.criteriosAtendidos = atendidos;
    }

    /** Valor de negócio entregue por story point: o critério de prioridade do PV3. */
    public BigDecimal valorPorPonto() {
        return BigDecimal.valueOf(valorNegocio).divide(BigDecimal.valueOf(storyPoints), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal horasConsumidas() {
        return getMedicoes().isEmpty()
                ? BigDecimal.ZERO
                : getMedicoes().get(getMedicoes().size() - 1).getQuantidadeExecutada();
    }
}
