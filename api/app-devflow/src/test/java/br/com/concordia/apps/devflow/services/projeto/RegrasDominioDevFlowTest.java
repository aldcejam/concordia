package br.com.concordia.apps.devflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.hot.medicao.GerenciadorMedicoesDevFlow;
import br.com.concordia.apps.devflow.services.hot.medicao.RegraStoryPoints;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.RecomendacaoSprintAgil;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.VerificadorAtrasosDevFlow;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

class RegrasDominioDevFlowTest {

    private DevFlowTestData dados;
    private GerenciadorMedicoesDevFlow medicoes;
    private VerificadorAtrasosDevFlow verificador;

    @BeforeEach
    void setUp() {
        dados = new DevFlowTestData(10);
        IProjetoSoftwareRepository repository = mock(IProjetoSoftwareRepository.class);
        when(repository.findById(dados.projeto.getId())).thenReturn(Optional.of(dados.projeto));
        IDependenciaRepository dependenciaRepository = mock(IDependenciaRepository.class);
        when(dependenciaRepository.findByProjetoId(dados.projeto.getId())).thenReturn(List.of());
        GerenciadorDependencias dependencias = new GerenciadorDependencias(dependenciaRepository);
        TransactionOperations tx = TransactionOperations.withoutTransaction();
        medicoes = new GerenciadorMedicoesDevFlow(new RegraStoryPoints(), dependencias, repository, tx);
        verificador = new VerificadorAtrasosDevFlow(new RecomendacaoSprintAgil(), dependencias, repository, tx);
    }

    private void apontar(AtividadeDevFlow item, int horas) {
        medicoes.registrarMedicao(
                dados.projeto.getId(),
                item.getId(),
                new MedicaoInput(null, BigDecimal.valueOf(horas), null, null, null));
    }

    @Test
    void estourarAEstimativaSemOsCriteriosAtendidosEAtraso() {
        AtividadeDevFlow login = dados.item("DF-1", 3, 20, 16, 1000);

        assertThat(medicoes.registrarMedicao(
                                dados.projeto.getId(),
                                login.getId(),
                                new MedicaoInput(null, BigDecimal.TEN, null, null, null))
                        .atrasada())
                .isFalse();
        assertThat(medicoes.registrarMedicao(
                                dados.projeto.getId(),
                                login.getId(),
                                new MedicaoInput(null, BigDecimal.valueOf(20), null, null, null))
                        .atrasada())
                .isTrue();
    }

    @Test
    void semDiasInformadosConverteAsHorasDeEstouroEmDiasDeOitoHoras() {
        AtividadeDevFlow login = dados.item("DF-1", 3, 20, 16, 1000);
        dados.item("DF-2", 2, 10, 8, 2000);
        apontar(login, 30);

        PlanoReprogramacao plano = verificador.analisarAtraso(
                dados.projeto.getId(), new AtrasoSprintInput(login.getId(), "API instável", null));

        assertThat(plano.diasAtraso()).as("14 horas além das 16 estimadas").isEqualTo(2);
    }

    @Test
    void soPuxaParaAFrenteItemQueNaoComecouNaoEstaProntoECabeNaVelocity() {
        AtividadeDevFlow atrasado = dados.item("DF-1", 3, 20, 16, 1000);
        AtividadeDevFlow emAndamento = dados.item("DF-2", 2, 10, 8, 2000);
        AtividadeDevFlow pronto = dados.item("DF-3", 2, 10, 8, 3000);
        AtividadeDevFlow grande = dados.item("DF-4", 13, 40, 40, 4000);
        AtividadeDevFlow livre = dados.item("DF-5", 5, 30, 12, 5000);
        apontar(emAndamento, 2);
        pronto.marcarCriterios(true);

        assertThatThrownBy(() ->
                        verificador.aplicarAdiantamento(dados.projeto.getId(), atrasado.getId(), emAndamento.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("já está em execução");
        assertThatThrownBy(
                        () -> verificador.aplicarAdiantamento(dados.projeto.getId(), atrasado.getId(), pronto.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("já está pronto");
        assertThatThrownBy(
                        () -> verificador.aplicarAdiantamento(dados.projeto.getId(), atrasado.getId(), grande.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("não cabe na velocity de 10 pontos");
        verificador.aplicarAdiantamento(dados.projeto.getId(), atrasado.getId(), livre.getId());
        assertThat(livre.getPosicao()).isBetween(1000.0, 2000.0);
    }
}
