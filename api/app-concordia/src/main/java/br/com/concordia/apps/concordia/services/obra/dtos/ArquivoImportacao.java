package br.com.concordia.apps.concordia.services.obra.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.io.InputStream;

/**
 * Arquivo enviado para importação, sem tipos HTTP. O {@code ObraService} ({@code @Validated}) valida estas restrições
 * com {@code @Valid}; o formato é decidido pelo {@code LeitorArquivoImportacao}, que conhece os parsers registrados.
 */
public record ArquivoImportacao(
        @NotBlank(message = ArquivoImportacao.SELECIONE) String nome,
        @Positive(message = ArquivoImportacao.SELECIONE) long tamanho,
        @NotNull(message = ArquivoImportacao.SELECIONE) InputStream conteudo) {

    public static final String SELECIONE = "Selecione um arquivo Excel (.xlsx ou .xls) ou CSV (.csv) com o orçamento.";
}
