package br.com.concordia.apps.concordia.services.hot.medicao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import java.math.BigDecimal;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class RegraFinanceiraObraTest {

    @Test
    void regraFinanceiraObraValidaECalculaPeso() {
        ProjetoObra obra = new ProjetoObra("Obra", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        AtividadeObra item1 = new AtividadeObra(obra, "A", "A", null, 1000.0, null, null);
        item1.atualizarDadosOrcamento(
                "A", "1", null, null, null, null, "UN", BigDecimal.ONE, null, null, null, new BigDecimal("300"));
        AtividadeObra item2 = new AtividadeObra(obra, "B", "B", null, 2000.0, null, null);
        item2.atualizarDadosOrcamento(
                "B", "2", null, null, null, null, "UN", BigDecimal.ONE, null, null, null, new BigDecimal("700"));
        obra.adicionarCronograma(item1, null);
        obra.adicionarCronograma(item2, null);

        RegraFinanceiraObra regra = new RegraFinanceiraObra();
        assertThat(regra.calcularPeso(item1, obra)).isEqualByComparingTo("30.0000");
        assertThat(regra.calcularPeso(item2, obra)).isEqualByComparingTo("70.0000");
        assertThatThrownBy(() -> regra.validarMedicao(
                        item1, new MedicaoInput(new BigDecimal("101"), BigDecimal.ONE, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void grupoEtapasObraConsolidaProgressoPonderadoPorValorOrcado() {
        ProjetoObra obra =
                new ProjetoObra("Obra Composite", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        AgrupamentoObra macro = new AgrupamentoObra(obra, "Macro", "1", null, 1000.0);
        AgrupamentoObra sub = new AgrupamentoObra(obra, "Sub", "1.1", macro, 2000.0);
        obra.adicionarCronograma(macro, null);
        obra.adicionarCronograma(sub, macro);

        AtividadeObra e1 = new AtividadeObra(obra, "Etapa 1", "Etapa 1", sub, 3000.0, null, 5);
        e1.atualizarDadosOrcamento(
                "Etapa 1",
                "1.1.1",
                null,
                null,
                null,
                null,
                "UN",
                BigDecimal.ONE,
                null,
                null,
                null,
                new BigDecimal("750"));
        AtividadeObra e2 = new AtividadeObra(obra, "Etapa 2", "Etapa 2", sub, 4000.0, null, 5);
        e2.atualizarDadosOrcamento(
                "Etapa 2",
                "1.1.2",
                null,
                null,
                null,
                null,
                "UN",
                BigDecimal.ONE,
                null,
                null,
                null,
                new BigDecimal("250"));
        obra.adicionarCronograma(e1, sub);
        obra.adicionarCronograma(e2, sub);

        e1.registrarMedicao(new BigDecimal("100"), BigDecimal.ONE, null, null, null);
        e2.registrarMedicao(new BigDecimal("20"), BigDecimal.ONE, null, null, null);

        RegraFinanceiraObra regra = new RegraFinanceiraObra();
        e1.propagarAvanco(regra);

        // (100 * 75 + 20 * 25) / 100 = 80.0000
        assertThat(sub.getProgressoConsolidado()).isEqualByComparingTo("80.0000");
        assertThat(macro.getProgressoConsolidado()).isEqualByComparingTo("80.0000");
        assertThat(obra.calcularProgressoGlobal(regra)).isEqualByComparingTo("80.0000");
    }
}
