package br.com.concordia.apps.concordia.services.obra.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.io.InputStream;

public record ArquivoImportacao(
        @NotBlank(message = ArquivoImportacao.SELECIONE) String nome,
        @Positive(message = ArquivoImportacao.SELECIONE) long tamanho,
        @NotNull(message = ArquivoImportacao.SELECIONE) InputStream conteudo) {

    public static final String SELECIONE = "Selecione um arquivo Excel (.xlsx ou .xls) ou CSV (.csv) com o orçamento.";
}
