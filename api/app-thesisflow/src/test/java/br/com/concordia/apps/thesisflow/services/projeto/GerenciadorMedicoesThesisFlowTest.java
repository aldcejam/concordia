package br.com.concordia.apps.thesisflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import br.com.concordia.apps.thesisflow.services.hot.medicao.GerenciadorMedicoesThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.medicao.RegraMetaPaginas;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

class GerenciadorMedicoesThesisFlowTest {

    private ThesisFlowTestData dados;
    private final List<Dependencia> dependencias = new ArrayList<>();
    private GerenciadorMedicoesThesisFlow gerenciador;

    @BeforeEach
    void setUp() {
        dados = new ThesisFlowTestData();
        IProjetoPesquisaRepository repository = mock(IProjetoPesquisaRepository.class);
        when(repository.findById(dados.projeto.getId())).thenReturn(Optional.of(dados.projeto));
        IDependenciaRepository dependenciaRepository = mock(IDependenciaRepository.class);
        when(dependenciaRepository.findByProjetoId(dados.projeto.getId())).thenReturn(dependencias);
        gerenciador = new GerenciadorMedicoesThesisFlow(
                new RegraMetaPaginas(),
                new GerenciadorDependencias(dependenciaRepository),
                repository,
                TransactionOperations.withoutTransaction());
    }

    private ComprovanteMedicao apontar(AtividadeThesisFlow secao, double quantidade) {
        return gerenciador.registrarMedicao(
                dados.projeto.getId(),
                secao.getId(),
                new MedicaoInput(null, BigDecimal.valueOf(quantidade), null, null, null));
    }

    private ComprovanteMedicao validar(AtividadeThesisFlow secao, double paginas) {
        return gerenciador.validarPaginas(dados.projeto.getId(), secao.getId(), BigDecimal.valueOf(paginas), null);
    }

    @Test
    void paginasEscritasSemValidacaoNaoMovemOAvanco() {
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 20, 2000);

        ComprovanteMedicao comprovante = apontar(intro, 12);

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("0.00");
        assertThat(intro.quantidadeExecutadaAtual()).isEqualByComparingTo("12");
    }

    @Test
    void validacaoDoOrientadorMoveOAvancoPreservaAsEscritasEPropagaParaOBloco() {
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 20, 2000);
        apontar(intro, 12);

        ComprovanteMedicao comprovante = validar(intro, 10);

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("50.00");
        assertThat(intro.getPaginasValidadas()).isEqualByComparingTo("10");
        assertThat(intro.quantidadeExecutadaAtual()).isEqualByComparingTo("12");
        assertThat(intro.obterPercentualAtual()).isEqualByComparingTo("50.00");
        assertThat(dados.bloco.getProgressoConsolidado()).isEqualByComparingTo("50.00");
        assertThat(intro.getMedicoes().get(1).getObservacao()).contains("Orientador validou 10 de 12 páginas.");
    }

    @Test
    void orientadorNaoValidaMaisPaginasDoQueAsEscritas() {
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 20, 2000);
        apontar(intro, 5);

        assertThatThrownBy(() -> validar(intro, 6))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("só 5 foram escritas");
    }

    @Test
    void secaoEmpiricaNaoTemPaginasAValidar() {
        AtividadeThesisFlow questionario = dados.empirica("SEC-Q", 50, "RESPOSTAS", null, false, false, 2000);
        apontar(questionario, 10);

        assertThatThrownBy(() -> validar(questionario, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empírica");
    }

    @Test
    void validacaoMantemOAtrasoInformadoNaUltimaMedicao() {
        AtividadeThesisFlow intro = dados.textual("SEC-I", NaturezaSecao.TEXTO_GERAL, 20, 2000);
        gerenciador.registrarMedicao(
                dados.projeto.getId(),
                intro.getId(),
                new MedicaoInput(null, BigDecimal.TEN, null, "Orientador em viagem", 7));

        validar(intro, 4);

        Medicao ultima = intro.getMedicoes().get(intro.getMedicoes().size() - 1);
        assertThat(ultima.getDiasAtraso()).isEqualTo(7);
        assertThat(ultima.getMotivoAtraso()).isEqualTo("Orientador em viagem");
    }

    @Test
    void rascunhoEmSecaoBloqueadaEhRecusadoMesmoComZeroPorCento() {
        AtividadeThesisFlow analise = dados.empirica("SEC-AN", 8, "TABELAS", null, false, false, 2000);
        AtividadeThesisFlow conclusao = dados.textual("SEC-C", NaturezaSecao.TEXTO_GERAL, 8, 3000);
        dependencias.add(new Dependencia(dados.projeto, analise, conclusao, TipoDependencia.FI, 0, true));

        assertThatThrownBy(() -> apontar(conclusao, 2))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("SEC-AN");
    }

    @Test
    void concluirAPredecessoraLiberaASucessora() {
        AtividadeThesisFlow comite = dados.empirica("SEC-CEP", 1, "PARECER", 6.0, true, false, 2000);
        AtividadeThesisFlow questionario = dados.empirica("SEC-Q", 50, "RESPOSTAS", 12.0, false, false, 3000);
        dependencias.add(new Dependencia(dados.projeto, comite, questionario, TipoDependencia.FI, 0, true));

        apontar(comite, 1);
        ComprovanteMedicao comprovante = apontar(questionario, 25);

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("50.00");
    }
}
