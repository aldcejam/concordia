package br.com.concordia.apps.devflow.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

/** Projeto concreto do DevFlow: um produto de software entregue em sprints com velocity fixa. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "projeto_devflow")
public class ProjetoDevFlow extends Projeto {

    /** Épico → item de backlog: o DevFlow limita a EAP a dois níveis. */
    public static final int NIVEL_MAXIMO = 2;

    @Column(name = "velocity_pontos", nullable = false)
    private Integer velocityPontos;

    @Column(length = 255)
    private String repositorio;

    public ProjetoDevFlow(@NonNull String descricao, @NonNull Integer velocityPontos, @Nullable String repositorio) {
        super(descricao, NIVEL_MAXIMO);
        if (velocityPontos <= 0) {
            throw new IllegalArgumentException("A velocity da sprint deve ser maior que zero.");
        }
        this.velocityPontos = velocityPontos;
        this.repositorio = repositorio;
    }

    public List<AtividadeDevFlow> getItensBacklog() {
        return listarAtividades().stream()
                .filter(AtividadeDevFlow.class::isInstance)
                .map(AtividadeDevFlow.class::cast)
                .toList();
    }

    public int totalStoryPoints() {
        return getItensBacklog().stream()
                .mapToInt(AtividadeDevFlow::getStoryPoints)
                .sum();
    }
}
