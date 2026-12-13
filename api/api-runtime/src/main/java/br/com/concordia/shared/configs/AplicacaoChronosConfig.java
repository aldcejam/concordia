package br.com.concordia.shared.configs;

import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Falha a subida quando {@code chronos.aplicacao} (variável {@code CHRONOS_APLICACAO}) não indica uma aplicação
 * conhecida. Sem isso o runtime subiria só com o framework, sem nenhum endpoint de negócio.
 */
@Configuration
public class AplicacaoChronosConfig {

    public static final Set<String> APLICACOES = Set.of("concordia", "devflow", "thesisflow");

    public AplicacaoChronosConfig(@Value("${chronos.aplicacao:}") String aplicacao) {
        if (!APLICACOES.contains(aplicacao)) {
            throw new IllegalStateException(
                    "Defina CHRONOS_APLICACAO (propriedade chronos.aplicacao) com uma destas aplicações: %s. Valor atual: '%s'."
                            .formatted(APLICACOES.stream().sorted().toList(), aplicacao));
        }
    }
}
