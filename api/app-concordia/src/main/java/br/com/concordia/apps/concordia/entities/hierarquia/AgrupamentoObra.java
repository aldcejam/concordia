package br.com.concordia.apps.concordia.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.NonNull;

/**
 * Grupo concreto da EAP de uma obra (macroetapa ou subetapa da planilha). Herda do framework toda a lógica do
 * Composite; é aqui que entram campos específicos de obra, se surgirem.
 */
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "agrupamento_obra")
public class AgrupamentoObra extends Agrupamento {

    public AgrupamentoObra(
            @NonNull Projeto projeto,
            @NonNull String nome,
            @Nullable String codigoEap,
            @Nullable Agrupamento pai,
            @Nullable Double posicao) {
        super(projeto, nome, codigoEap, pai, posicao);
    }
}
