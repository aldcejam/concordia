package br.com.concordia.apps.devflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.services.hot.medicao.RegraStoryPoints;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RegraStoryPointsTest {

    private final RegraStoryPoints regra = new RegraStoryPoints();

    private static MedicaoInput horas(double h) {
        return new MedicaoInput(null, BigDecimal.valueOf(h), null, null, null);
    }

    @Test
    void avancoEhHorasConsumidasSobreEstimadas() {
        DevFlowTestData dados = new DevFlowTestData(20);
        AtividadeDevFlow item = dados.item("DF-1", 5, 40, 20, 2000);

        assertThat(regra.calcularPercentual(item, horas(5))).isEqualByComparingTo("25.00");
    }

    @Test
    void semCriteriosAtendidosOAvancoParaEm99MesmoEstourandoAsHoras() {
        DevFlowTestData dados = new DevFlowTestData(20);
        AtividadeDevFlow item = dados.item("DF-1", 5, 40, 20, 2000);

        assertThat(regra.calcularPercentual(item, horas(30))).isEqualByComparingTo(RegraStoryPoints.LIMITE_SEM_ACEITE);

        item.marcarCriterios(true);
        assertThat(regra.calcularPercentual(item, horas(12))).isEqualByComparingTo("100.00");
    }

    @Test
    void pesoEhAFracaoDeStoryPointsDoProjeto() {
        DevFlowTestData dados = new DevFlowTestData(20);
        AtividadeDevFlow a = dados.item("DF-1", 3, 10, 8, 2000);
        dados.item("DF-2", 5, 10, 8, 3000);
        dados.item("DF-3", 2, 10, 8, 4000);

        assertThat(regra.calcularPeso(a, dados.projeto)).isEqualByComparingTo("30.0000");
    }

    @Test
    void exigeHorasNaoNegativas() {
        DevFlowTestData dados = new DevFlowTestData(20);
        AtividadeDevFlow item = dados.item("DF-1", 5, 40, 20, 2000);

        assertThatThrownBy(() -> regra.validarMedicao(item, new MedicaoInput(null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> regra.validarMedicao(item, horas(-1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void storyPointsForaDeFibonacciSaoRecusados() {
        DevFlowTestData dados = new DevFlowTestData(20);
        assertThatThrownBy(() -> dados.item("DF-9", 4, 10, 8, 2000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Fibonacci");
    }
}
