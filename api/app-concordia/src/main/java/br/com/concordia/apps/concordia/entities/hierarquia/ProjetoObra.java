package br.com.concordia.apps.concordia.entities.hierarquia;

import br.com.chronos.entities.hierarquia.Projeto;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.ZoneId;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "projeto_obra")
public class ProjetoObra extends Projeto {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_empresa")
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private UnidadeFederativa uf;

    @Column(nullable = false, length = 50)
    private ZoneId fusoHorario;

    public ProjetoObra(
            @NonNull String descricao,
            @NonNull UnidadeFederativa uf,
            @NonNull ZoneId fusoHorario,
            @Nullable Empresa empresa) {
        super(descricao);
        this.empresa = empresa;
        this.uf = uf;
        this.fusoHorario = fusoHorario;
    }

    public void atualizar(
            @NonNull String descricao,
            @NonNull UnidadeFederativa uf,
            @NonNull ZoneId fusoHorario,
            @Nullable Empresa empresa) {
        atualizarDescricao(descricao);
        this.uf = uf;
        this.fusoHorario = fusoHorario;
        this.empresa = empresa;
    }

    public void atualizarParcial(
            @Nullable String descricao,
            @Nullable UnidadeFederativa uf,
            @Nullable ZoneId fusoHorario,
            @Nullable Empresa empresa) {
        if (descricao != null) {
            atualizarDescricao(descricao);
        }
        if (uf != null) {
            this.uf = uf;
        }
        if (fusoHorario != null) {
            this.fusoHorario = fusoHorario;
        }
        if (empresa != null) {
            this.empresa = empresa;
        }
    }

    public List<AtividadeObra> getItensSinapi() {
        return listarAtividades().stream()
                .filter(AtividadeObra.class::isInstance)
                .map(AtividadeObra.class::cast)
                .toList();
    }
}
