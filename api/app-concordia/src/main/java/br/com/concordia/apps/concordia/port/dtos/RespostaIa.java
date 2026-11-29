package br.com.concordia.apps.concordia.port.dtos;

import java.util.List;

/** Resposta da porta de IA; {@code disponivel=false} indica que o provedor falhou e o fallback deve ser usado. */
public record RespostaIa(String mensagem, List<SugestaoIaResultado> sugestoes, boolean disponivel) {
    public RespostaIa(String mensagem, List<SugestaoIaResultado> sugestoes) {
        this(mensagem, sugestoes, true);
    }

    public static RespostaIa indisponivel(String mensagem) {
        return new RespostaIa(mensagem, List.of(), false);
    }
}
