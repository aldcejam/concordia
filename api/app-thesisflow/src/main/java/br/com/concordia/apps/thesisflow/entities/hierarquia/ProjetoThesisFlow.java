package br.com.concordia.apps.thesisflow.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Projeto;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "projeto_thesisflow")
public class ProjetoThesisFlow extends Projeto {

    public static final int NIVEL_MAXIMO = 2;

    @Column(length = 160)
    private String autor;

    @Column(nullable = false, length = 160)
    private String orientador;

    @Column(length = 160)
    private String programa;

    public ProjetoThesisFlow(
            @NonNull String titulo, @Nullable String autor, @NonNull String orientador, @Nullable String programa) {
        super(titulo, NIVEL_MAXIMO);
        if (orientador.isBlank()) {
            throw new IllegalArgumentException("Informe o orientador do trabalho.");
        }
        this.autor = autor;
        this.orientador = orientador;
        this.programa = programa;
    }

    public List<AtividadeThesisFlow> getCapitulos() {
        return listarAtividades().stream()
                .filter(AtividadeThesisFlow.class::isInstance)
                .map(AtividadeThesisFlow.class::cast)
                .toList();
    }

    public BigDecimal totalMetaPaginas() {
        return getCapitulos().stream()
                .filter(AtividadeThesisFlow::isMedidaEmPaginas)
                .map(AtividadeThesisFlow::getMetaQuantidade)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalPaginasValidadas() {
        return getCapitulos().stream()
                .filter(AtividadeThesisFlow::isMedidaEmPaginas)
                .map(AtividadeThesisFlow::getPaginasValidadas)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalPesoEstimado() {
        return getCapitulos().stream()
                .map(AtividadeThesisFlow::getPesoEstimado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
