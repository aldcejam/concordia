package br.com.chronos.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.hibernate.annotations.UuidGenerator;

import br.com.chronos.entities.hierarquia.Atividade;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "medicao")
public class Medicao {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_atividade", nullable = false)
    private Atividade atividade;

    @Column(name = "percentual_executado", nullable = false, precision = 5, scale = 2)
    private BigDecimal percentualExecutado;

    @Column(name = "quantidade_executada", nullable = false, precision = 15, scale = 2)
    private BigDecimal quantidadeExecutada;

    @Column(length = 1000)
    private String observacao;

    @Column(name = "motivo_atraso", length = 500)
    private String motivoAtraso;

    @Column(name = "dias_atraso")
    private Integer diasAtraso;

    @Column(name = "registrada_em", nullable = false)
    private OffsetDateTime registradaEm;

    public Medicao(
            @NonNull Atividade atividade,
            @NonNull BigDecimal percentualExecutado,
            @NonNull BigDecimal quantidadeExecutada,
            String observacao,
            String motivoAtraso,
            Integer diasAtraso) {
        this.atividade = atividade;
        this.percentualExecutado = percentualExecutado;
        this.quantidadeExecutada = quantidadeExecutada;
        this.observacao = observacao;
        this.motivoAtraso = motivoAtraso;
        this.diasAtraso = diasAtraso;
        this.registradaEm = OffsetDateTime.now();
    }
}
