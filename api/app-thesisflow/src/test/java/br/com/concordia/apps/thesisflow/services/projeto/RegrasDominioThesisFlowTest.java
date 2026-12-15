package br.com.concordia.apps.thesisflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import br.com.concordia.apps.thesisflow.services.hot.medicao.GerenciadorMedicoesThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.medicao.RegraMetaPaginas;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.RecomendacaoFrenteTeorica;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.VerificadorAtrasosThesisFlow;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.AtrasoPesquisaInput;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

class RegrasDominioThesisFlowTest {

    private ThesisFlowTestData dados;
    private IDependenciaRepository dependenciaRepository;
    private GerenciadorMedicoesThesisFlow medicoes;
    private VerificadorAtrasosThesisFlow verificador;

    @BeforeEach
    void setUp() {
        dados = new ThesisFlowTestData();
        IProjetoPesquisaRepository repository = mock(IProjetoPesquisaRepository.class);
        when(repository.findById(dados.projeto.getId())).thenReturn(Optional.of(dados.projeto));
        dependenciaRepository = mock(IDependenciaRepository.class);
        when(dependenciaRepository.findByProjetoId(dados.projeto.getId())).thenReturn(List.of());
        GerenciadorDependencias dependencias = new GerenciadorDependencias(dependenciaRepository);
        TransactionOperations tx = TransactionOperations.withoutTransaction();
        medicoes = new GerenciadorMedicoesThesisFlow(new RegraMetaPaginas(), dependencias, repository, tx);
        verificador = new VerificadorAtrasosThesisFlow(new RecomendacaoFrenteTeorica(), dependencias, repository, tx);
    }

    private ComprovanteMedicao escrever(AtividadeThesisFlow secao, int paginas) {
        return medicoes.registrarMedicao(
                dados.projeto.getId(),
                secao.getId(),
                new MedicaoInput(null, BigDecimal.valueOf(paginas), null, null, null));
    }

    private static void comPrazo(AtividadeThesisFlow secao, int diasDecorridos, int prazo) {
        ReflectionTestUtils.setField(secao, "inicio", OffsetDateTime.now().minusDays(diasDecorridos));
        ReflectionTestUtils.setField(secao, "prazoEsperadoDias", prazo);
    }

    @Test
    void escreverAbaixoDoRitmoQueOPrazoPedeEAtraso() {
        AtividadeThesisFlow revisao = dados.textual("SEC-1.1", NaturezaSecao.SLR, 20, 1000);
        comPrazo(revisao, 15, 30);

        assertThat(escrever(revisao, 4).atrasada())
                .as("metade do prazo e 20%% escrito")
                .isTrue();
        assertThat(escrever(revisao, 8).atrasada())
                .as("40%% escrito, dentro da tolerância de 15 pontos")
                .isFalse();
    }

    @Test
    void semDiasInformadosUsaOsDiasAlemDoPrazoDaSecao() {
        AtividadeThesisFlow comite = dados.empirica("SEC-2.1", 1, "PARECER", 5.0, true, false, 1000);
        comPrazo(comite, 40, 30);
        dados.textual("SEC-1.1", NaturezaSecao.FUNDAMENTACAO, 15, 2000);

        PlanoReprogramacao plano = verificador.analisarAtraso(
                dados.projeto.getId(), new AtrasoPesquisaInput(comite.getId(), "Comitê sem reunião", null));

        assertThat(plano.diasAtraso()).isEqualTo(10);
    }

    @Test
    void soAdiantaFrenteTeoricaIndependenteQueAindaNaoFoiEscrita() {
        AtividadeThesisFlow comite = dados.empirica("SEC-2.1", 1, "PARECER", 5.0, true, false, 1000);
        AtividadeThesisFlow coleta = dados.empirica("SEC-2.2", 50, "RESPOSTAS", 10.0, false, false, 2000);
        AtividadeThesisFlow rascunho = dados.textual("SEC-1.1", NaturezaSecao.FUNDAMENTACAO, 15, 3000);
        AtividadeThesisFlow abnt = dados.formatacao("SEC-3.1", 8, 4000);
        escrever(rascunho, 3);

        assertThatThrownBy(() -> verificador.aplicarAdiantamento(dados.projeto.getId(), comite.getId(), coleta.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("coleta empírica, comitê ou cluster");
        assertThatThrownBy(
                        () -> verificador.aplicarAdiantamento(dados.projeto.getId(), comite.getId(), rascunho.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("já está em execução");
        verificador.aplicarAdiantamento(dados.projeto.getId(), comite.getId(), abnt.getId());
        assertThat(abnt.getPosicao()).isBetween(1000.0, 2000.0);
    }

    @Test
    void rascunhoSemValidacaoNaoEntraComoCandidataLivreENemDependentePodeSerAdiantada() {
        AtividadeThesisFlow comite = dados.empirica("SEC-2.1", 1, "PARECER", 5.0, true, false, 1000);
        AtividadeThesisFlow rascunho = dados.textual("SEC-1.1", NaturezaSecao.FUNDAMENTACAO, 15, 2000);
        AtividadeThesisFlow dependente = dados.textual("SEC-1.2", NaturezaSecao.SLR, 15, 3000);
        AtividadeThesisFlow livre = dados.formatacao("SEC-3.1", 8, 4000);
        escrever(rascunho, 3);
        when(dependenciaRepository.findByProjetoId(dados.projeto.getId()))
                .thenReturn(List.of(new Dependencia(dados.projeto, comite, dependente, TipoDependencia.FI, 0, true)));

        PlanoReprogramacao plano = verificador.analisarAtraso(
                dados.projeto.getId(), new AtrasoPesquisaInput(comite.getId(), "Comitê sem reunião", 5));

        assertThat(plano.sugestoes()).extracting(SugestaoAdiantamento::codigo).containsExactly("SEC-3.1");
        assertThatThrownBy(() ->
                        verificador.aplicarAdiantamento(dados.projeto.getId(), comite.getId(), dependente.getId()))
                .isInstanceOf(ConflitoException.class);
    }
}
