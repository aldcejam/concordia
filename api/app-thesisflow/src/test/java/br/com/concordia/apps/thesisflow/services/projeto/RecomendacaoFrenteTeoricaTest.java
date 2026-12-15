package br.com.concordia.apps.thesisflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.RecomendacaoFrenteTeorica;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecomendacaoFrenteTeoricaTest {

    private final RecomendacaoFrenteTeorica regra = new RecomendacaoFrenteTeorica();
    private final ThesisFlowTestData dados = new ThesisFlowTestData();

    private ResultadoRecomendacao recomendar(AtividadeThesisFlow atrasada, AtividadeThesisFlow... livres) {
        return regra.recomendar(
                atrasada, List.of(livres), new ContextoAtraso(atrasada.getId(), "Parecer pendente", 15));
    }

    private static List<String> codigos(ResultadoRecomendacao resultado) {
        return resultado.sugestoes().stream().map(SugestaoAdiantamento::codigo).toList();
    }

    @Test
    void priorizaFundamentacaoESlrDepoisTextuaisDepoisAbntELimitaADuas() {
        AtividadeThesisFlow comite = dados.empirica("SEC-CEP", 1, "PARECER", 6.0, true, false, 1000);
        AtividadeThesisFlow abnt = dados.formatacao("SEC-ABNT", 30, 2000);
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 25, 3000);
        AtividadeThesisFlow slr = dados.textual("SEC-SLR", NaturezaSecao.SLR, 15, 4000);
        AtividadeThesisFlow fundamentacao = dados.textual("SEC-F", NaturezaSecao.FUNDAMENTACAO, 18, 5000);

        ResultadoRecomendacao resultado = recomendar(comite, abnt, intro, slr, fundamentacao);

        assertThat(codigos(resultado)).containsExactly("SEC-F", "SEC-SLR");
        assertThat(resultado.parecer()).startsWith("Atraso no comitê de ética em SEC-CEP");
    }

    @Test
    void abntEntraQuandoNaoHaOutraFrenteTeorica() {
        AtividadeThesisFlow benchmark = dados.empirica("SEC-B", 10, "EXECUCOES", 10.0, false, true, 1000);
        AtividadeThesisFlow slr = dados.textual("SEC-SLR", NaturezaSecao.SLR, 15, 2000);
        AtividadeThesisFlow abnt = dados.formatacao("SEC-ABNT", 10, 3000);

        ResultadoRecomendacao resultado = recomendar(benchmark, abnt, slr);

        assertThat(codigos(resultado)).containsExactly("SEC-SLR", "SEC-ABNT");
        assertThat(resultado.parecer()).startsWith("Atraso no benchmark do cluster");
        assertThat(resultado.sugestoes().get(1).justificativa()).contains("ABNT/BibTeX");
    }

    @Test
    void descartaEmpiricasESecoesDependentesDeComiteOuCluster() {
        AtividadeThesisFlow atrasada = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 10, 1000);
        AtividadeThesisFlow questionario = dados.empirica("SEC-Q", 50, "RESPOSTAS", 12.0, false, false, 2000);
        AtividadeThesisFlow comite = dados.secao(
                "SEC-CEP", TipoSecaoPesquisa.TEXTUAL, NaturezaSecao.TEXTO_GERAL, 10, null, 6.0, true, false, 3000);
        AtividadeThesisFlow cluster = dados.secao(
                "SEC-CLU", TipoSecaoPesquisa.TEXTUAL, NaturezaSecao.TEXTO_GERAL, 18, null, 8.0, false, true, 4000);

        ResultadoRecomendacao resultado = recomendar(atrasada, questionario, comite, cluster);

        assertThat(resultado.sugestoes()).isEmpty();
        assertThat(resultado.parecer()).contains("nenhuma frente teórica");
    }

    @Test
    void mesmaOrdemParaQualquerAtraso() {
        AtividadeThesisFlow atrasada = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 10, 1000);
        AtividadeThesisFlow abnt = dados.formatacao("SEC-ABNT", 10, 2000);
        AtividadeThesisFlow conclusao = dados.textual("SEC-C", NaturezaSecao.TEXTO_GERAL, 8, 3000);

        ResultadoRecomendacao resultado = recomendar(atrasada, abnt, conclusao);

        assertThat(codigos(resultado)).containsExactly("SEC-C", "SEC-ABNT");
        assertThat(resultado.parecer()).startsWith("Atraso em SEC-I");
    }

    @Test
    void desempataPeloMaiorPesoEDepoisPelaPosicao() {
        AtividadeThesisFlow atrasada = dados.empirica("SEC-B", 10, "EXECUCOES", null, false, true, 1000);
        AtividadeThesisFlow menor = dados.textual("SEC-F1", NaturezaSecao.FUNDAMENTACAO, 5, 2000);
        AtividadeThesisFlow maior = dados.textual("SEC-F2", NaturezaSecao.FUNDAMENTACAO, 12, 3000);
        AtividadeThesisFlow empate = dados.textual("SEC-F3", NaturezaSecao.SLR, 12, 4000);

        assertThat(codigos(recomendar(atrasada, menor, empate, maior))).containsExactly("SEC-F2", "SEC-F3");
    }
}
