package br.com.concordia.apps.devflow.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

/** Grupo concreto do DevFlow: um épico que agrupa histórias e tarefas e consolida o avanço delas. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "agrupamento_devflow")
public class AgrupamentoDevFlow extends Agrupamento {

    @Column(length = 1000)
    private String objetivo;

    public AgrupamentoDevFlow(
            @NonNull Projeto projeto,
            @NonNull String nome,
            @Nullable String chave,
            @Nullable Agrupamento pai,
            @Nullable Double posicao,
            @Nullable String objetivo) {
        super(projeto, nome, chave, pai, posicao);
        this.objetivo = objetivo;
    }

    public void definirObjetivo(@Nullable String objetivo) {
        this.objetivo = objetivo;
    }
}
