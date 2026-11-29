package br.com.chronos.entities.dependencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UuidGenerator;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;

/** Vínculo de precedência entre duas atividades do mesmo projeto (UC06). */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "dependencia",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_dependencia_par",
                        columnNames = {"id_atividade_predecessora", "id_atividade_sucessora"}))
public class Dependencia {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_projeto", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Projeto projeto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_atividade_predecessora", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Atividade predecessora;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_atividade_sucessora", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Atividade sucessora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private TipoDependencia tipo;

    @Column(name = "desfasamento_dias", nullable = false)
    private int desfasamentoDias;

    @Column(nullable = false)
    private boolean obrigatoria;

    @Column(name = "criada_em", nullable = false)
    private OffsetDateTime criadaEm;

    public Dependencia(
            @NonNull Projeto projeto,
            @NonNull Atividade predecessora,
            @NonNull Atividade sucessora,
            @NonNull TipoDependencia tipo,
            int desfasamentoDias,
            boolean obrigatoria) {
        if (predecessora == sucessora) {
            throw new IllegalArgumentException("Uma atividade não pode depender de si mesma.");
        }
        this.projeto = projeto;
        this.predecessora = predecessora;
        this.sucessora = sucessora;
        this.tipo = tipo;
        this.desfasamentoDias = desfasamentoDias;
        this.obrigatoria = obrigatoria;
        this.criadaEm = OffsetDateTime.now();
    }

    public void atualizar(@NonNull TipoDependencia tipo, int desfasamentoDias, boolean obrigatoria) {
        this.tipo = tipo;
        this.desfasamentoDias = desfasamentoDias;
        this.obrigatoria = obrigatoria;
    }
}
