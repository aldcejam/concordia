package br.com.concordia.apps.concordia.services.obra.dtos;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.ByteArrayInputStream;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Restrições que o ObraService aplica ao arquivo com {@code @Valid}; o formato fica com o LeitorArquivoImportacao. */
class ArquivoImportacaoTest {
    private static jakarta.validation.ValidatorFactory fabrica;
    private static Validator validator;

    @BeforeAll
    static void criarValidator() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validator = fabrica.getValidator();
    }

    @AfterAll
    static void fecharValidator() {
        fabrica.close();
    }

    private static Set<String> mensagens(ArquivoImportacao arquivo) {
        return validator.validate(arquivo).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    private static ArquivoImportacao arquivo(String nome) {
        return new ArquivoImportacao(nome, 10, new ByteArrayInputStream(new byte[10]));
    }

    @Test
    void aceitaArquivoComConteudo() {
        assertThat(mensagens(arquivo("qualquer.ext"))).isEmpty();
    }

    @Test
    void recusaArquivoVazioOuAusente() {
        assertThat(mensagens(new ArquivoImportacao("orcamento.xlsx", 0, null)))
                .containsExactly(ArquivoImportacao.SELECIONE);
        assertThat(mensagens(new ArquivoImportacao(null, 0, null))).containsExactly(ArquivoImportacao.SELECIONE);
    }
}
