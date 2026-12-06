package br.com.concordia.apps.devflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.RecomendacaoSprintAgil;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecomendacaoSprintAgilTest {

    @Test
    void priorizaValorPorPontoERespeitaAVelocity() {
        DevFlowTestData dados = new DevFlowTestData(10);
        AtividadeDevFlow atrasado = dados.item("API-1", 8, 50, 30, 2000);
        AtividadeDevFlow baixoRetorno = dados.item("UI-1", 8, 16, 20, 3000); // 2 por ponto
        AtividadeDevFlow altoRetorno = dados.item("UI-2", 3, 30, 10, 4000); // 10 por ponto
        AtividadeDevFlow medio = dados.item("UI-3", 5, 25, 12, 5000); // 5 por ponto
        AtividadeDevFlow estoura = dados.item("UI-4", 5, 20, 12, 6000); // 4 por ponto, não cabe depois de 3+5

        ResultadoRecomendacao resultado = new RecomendacaoSprintAgil()
                .recomendar(
                        atrasado,
                        List.of(baixoRetorno, altoRetorno, medio, estoura),
                        new ContextoAtraso(atrasado.getId(), "API de pagamento bloqueada", 3));

        assertThat(resultado.sugestoes())
                .extracting(SugestaoAdiantamento::codigo)
                .containsExactly("UI-2", "UI-3");
        assertThat(resultado.parecer()).contains("8 de 10 pontos");
        assertThat(resultado.sugestoes().get(0).justificativa()).contains("Não depende de API-1");
    }

    @Test
    void semItemQueCaibaNaVelocityDevolveParecerExplicativo() {
        DevFlowTestData dados = new DevFlowTestData(3);
        AtividadeDevFlow atrasado = dados.item("API-1", 8, 50, 30, 2000);
        AtividadeDevFlow grande = dados.item("UI-1", 13, 80, 40, 3000);

        ResultadoRecomendacao resultado = new RecomendacaoSprintAgil()
                .recomendar(atrasado, List.of(grande), new ContextoAtraso(atrasado.getId(), "x", 1));

        assertThat(resultado.sugestoes()).isEmpty();
        assertThat(resultado.parecer()).contains("velocity de 3 pontos");
    }
}
