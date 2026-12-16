package br.com.chronos.entities.hierarquia;

import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import jakarta.annotation.Nullable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "cronograma")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Cronograma {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_projeto", nullable = false)
    private Projeto projeto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pai")
    private Agrupamento pai;

    @Column(nullable = false, length = 2000)
    private String nome;

    @Column(name = "codigo", length = 80)
    private String codigo;

    @Column(nullable = false)
    private Double posicao = 1000.0;

    protected Cronograma(
            @NonNull Projeto projeto, @NonNull String nome, @Nullable Agrupamento pai, @Nullable Double posicao) {
        this.projeto = projeto;
        this.nome = nome;
        this.pai = pai;
        if (posicao != null) {
            this.posicao = posicao;
        }
    }

    protected void atualizarIdentificacao(@NonNull String nome, @Nullable String codigo) {
        this.nome = nome;
        this.codigo = codigo;
    }

    public void definirPai(@Nullable Agrupamento novoPai) {
        this.pai = novoPai;
    }

    public int getNivel() {
        return pai == null ? 1 : pai.getNivel() + 1;
    }

    public abstract <TipoAtividade extends Atividade> BigDecimal calcularProgresso(
            IRegraCalculoProgresso<TipoAtividade> regra);

    public abstract <TipoAtividade extends Atividade> BigDecimal calcularPeso(
            IRegraCalculoProgresso<TipoAtividade> regra);

    public <TipoAtividade extends Atividade> void propagarAvanco(IRegraCalculoProgresso<TipoAtividade> regra) {
        if (pai != null) {
            pai.propagarAvanco(regra);
        }
    }

    public void moverParaLogoApos(@Nullable Cronograma referencia, @NonNull Double novaPosicao) {
        this.posicao = novaPosicao;
        if (referencia != null && referencia.getPai() != null) {
            if (this.pai != null && !this.pai.equals(referencia.getPai())) {
                this.pai.getFilhos().remove(this);
            }
            this.pai = referencia.getPai();
            if (!this.pai.getFilhos().contains(this)) {
                this.pai.getFilhos().add(this);
            }
        }
    }
}
