package br.com.concordia.apps.thesisflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.services.hot.medicao.RegraMetaPaginas;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class RegraMetaPaginasTest {

    private final RegraMetaPaginas regra = new RegraMetaPaginas();
    private final ThesisFlowTestData dados = new ThesisFlowTestData();

    private static MedicaoInput medicao(double quantidade) {
        return new MedicaoInput(null, BigDecimal.valueOf(quantidade), null, null, null);
    }

    private static void validar(AtividadeThesisFlow secao, double paginas) {
        ReflectionTestUtils.setField(secao, "paginasValidadas", BigDecimal.valueOf(paginas));
    }

    @Test
    void secaoTextualAvancaSoPelasPaginasValidadasNaoPelasEscritas() {
        AtividadeThesisFlow fundamentacao = dados.textual("SEC-1", NaturezaSecao.FUNDAMENTACAO, 20, 2000);

        assertThat(regra.calcularPercentual(fundamentacao, medicao(15))).isEqualByComparingTo("0.00");

        validar(fundamentacao, 5);
        assertThat(regra.calcularPercentual(fundamentacao, medicao(15))).isEqualByComparingTo("25.00");
    }

    @Test
    void secaoDeFormatacaoSegueAMesmaRegraDasTextuais() {
        AtividadeThesisFlow abnt = dados.formatacao("SEC-ABNT", 10, 2000);
        validar(abnt, 4);

        assertThat(regra.calcularPercentual(abnt, medicao(10))).isEqualByComparingTo("40.00");
        assertThat(abnt.getUnidadeMedida()).isEqualTo("PAGINAS");
    }

    @Test
    void secaoEmpiricaAvancaPorUnidadesConcluidasSemValidacao() {
        AtividadeThesisFlow questionario = dados.empirica("SEC-Q", 50, "RESPOSTAS", 12.0, false, false, 2000);

        assertThat(regra.calcularPercentual(questionario, medicao(20))).isEqualByComparingTo("40.00");
    }

    @Test
    void percentualNaoPassaDeCem() {
        AtividadeThesisFlow questionario = dados.empirica("SEC-Q", 50, "RESPOSTAS", null, false, false, 2000);
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 10, 3000);
        validar(intro, 12);

        assertThat(regra.calcularPercentual(questionario, medicao(80))).isEqualByComparingTo("100.00");
        assertThat(regra.calcularPercentual(intro, medicao(12))).isEqualByComparingTo("100.00");
    }

    @Test
    void recusaPaginasEscritasAbaixoDasJaValidadas() {
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 10, 2000);
        validar(intro, 6);

        assertThatThrownBy(() -> regra.validarMedicao(intro, medicao(5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SEC-I");
    }

    @Test
    void recusaQuantidadeAusenteOuNegativa() {
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 10, 2000);

        assertThatThrownBy(() -> regra.validarMedicao(intro, new MedicaoInput(null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> regra.validarMedicao(intro, medicao(-1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pesoEhAFracaoDoPesoEstimadoEmPaginasEquivalentes() {
        AtividadeThesisFlow fundamentacao = dados.textual("SEC-1", NaturezaSecao.FUNDAMENTACAO, 18, 2000);
        AtividadeThesisFlow comite = dados.empirica("SEC-CEP", 1, "PARECER", 6.0, true, false, 3000);
        AtividadeThesisFlow questionario = dados.empirica("SEC-Q", 100, "RESPOSTAS", 12.0, false, false, 4000);

        assertThat(regra.calcularPeso(fundamentacao, dados.projeto)).isEqualByComparingTo("50.0000");
        assertThat(regra.calcularPeso(comite, dados.projeto)).isEqualByComparingTo("16.6667");
        assertThat(regra.calcularPeso(questionario, dados.projeto)).isEqualByComparingTo("33.3333");
    }
}
