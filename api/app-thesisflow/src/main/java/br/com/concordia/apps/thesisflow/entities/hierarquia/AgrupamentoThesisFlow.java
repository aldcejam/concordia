package br.com.concordia.apps.thesisflow.entities.hierarquia;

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

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "agrupamento_thesisflow")
public class AgrupamentoThesisFlow extends Agrupamento {

    @Column(length = 1000)
    private String ementa;

    public AgrupamentoThesisFlow(
            @NonNull Projeto projeto,
            @NonNull String nome,
            @Nullable String codigo,
            @Nullable Agrupamento pai,
            @Nullable Double posicao,
            @Nullable String ementa) {
        super(projeto, nome, codigo, pai, posicao);
        this.ementa = ementa;
    }

    public void definirEmenta(@Nullable String ementa) {
        this.ementa = ementa;
    }
}
