package br.com.concordia.apps.devflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.hot.criacao.FabricaCronogramaDevFlow;
import br.com.concordia.apps.devflow.services.hot.medicao.GerenciadorMedicoesDevFlow;
import br.com.concordia.apps.devflow.services.hot.medicao.RegraStoryPoints;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.RecomendacaoSprintAgil;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.VerificadorAtrasosDevFlow;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryOutput;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

/** O fluxo frozen de medição rodando com o PV2 do DevFlow: horas viram percentual, que alimenta o bloqueio. */
class GerenciadorMedicoesDevFlowTest {

    private DevFlowTestData dados;
    private final List<Dependencia> dependencias = new ArrayList<>();
    private GerenciadorMedicoesDevFlow gerenciador;
    private CronogramaSoftwareService cronogramaService;
    private ProjetoSoftwareService service;

    @BeforeEach
    void setUp() {
        dados = new DevFlowTestData(20);
        IProjetoSoftwareRepository repository = mock(IProjetoSoftwareRepository.class);
        when(repository.findById(dados.projeto.getId())).thenReturn(Optional.of(dados.projeto));
        when(repository.save(dados.projeto)).thenReturn(dados.projeto);
        IDependenciaRepository dependenciaRepository = mock(IDependenciaRepository.class);
        when(dependenciaRepository.findByProjetoId(dados.projeto.getId())).thenReturn(dependencias);
        RegraStoryPoints regra = new RegraStoryPoints();
        GerenciadorDependencias gerenciadorDependencias = new GerenciadorDependencias(dependenciaRepository);
        TransactionOperations tx = TransactionOperations.withoutTransaction();
        gerenciador = new GerenciadorMedicoesDevFlow(regra, gerenciadorDependencias, repository, tx);
        var cronograma = new GerenciadorCronograma<>(new FabricaCronogramaDevFlow(), repository, dependenciaRepository);
        cronogramaService = new CronogramaSoftwareService(repository, cronograma, regra, gerenciadorDependencias);
        service = new ProjetoSoftwareService(
                cronogramaService,
                cronograma,
                gerenciador,
                new VerificadorAtrasosDevFlow(new RecomendacaoSprintAgil(), gerenciadorDependencias, repository, tx));
    }

    @Test
    void horasConsumidasViramPercentualEPropagamParaOEpico() {
        AtividadeDevFlow item = dados.item("DF-1", 5, 40, 20, 2000);

        ComprovanteMedicao comprovante = gerenciador.registrarMedicao(
                dados.projeto.getId(), item.getId(), new MedicaoInput(null, BigDecimal.TEN, null, null, null));

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("50.00");
        assertThat(dados.epico.getProgressoConsolidado()).isEqualByComparingTo("50.00");
    }

    @Test
    void itemComPredecessoraPendenteFicaBloqueadoMesmoSemPercentualInformado() {
        AtividadeDevFlow api = dados.item("API-1", 5, 40, 20, 2000);
        AtividadeDevFlow tela = dados.item("UI-1", 3, 30, 10, 3000);
        dependencias.add(new Dependencia(dados.projeto, api, tela, TipoDependencia.FI, 0, true));

        assertThatThrownBy(() -> gerenciador.registrarMedicao(
                        dados.projeto.getId(), tela.getId(), new MedicaoInput(null, BigDecimal.ONE, null, null, null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("API-1");
    }

    @Test
    void atualizarCriteriosRegistraMedicaoPropagaAvancoParaEpicoELiberaSucessora() {
        AtividadeDevFlow api = dados.item("API-1", 5, 40, 20, 2000);
        AtividadeDevFlow tela = dados.item("UI-1", 5, 30, 10, 3000);
        dependencias.add(new Dependencia(dados.projeto, api, tela, TipoDependencia.FI, 0, true));

        service.apontarHoras(
                dados.projeto.getId(), api.getId(), new MedicaoInput(null, BigDecimal.TEN, null, null, null));
        assertThat(dados.epico.getProgressoConsolidado()).isEqualByComparingTo("25.00");

        UserStoryOutput aceito = service.atualizarCriterios(dados.projeto.getId(), api.getId(), true);

        assertThat(aceito.criteriosAtendidos()).isTrue();
        assertThat(aceito.horasConsumidas()).isEqualByComparingTo("10");
        assertThat(aceito.percentualAtual()).isEqualByComparingTo("100.00");
        assertThat(dados.epico.getProgressoConsolidado()).isEqualByComparingTo("50.00");
        assertThat(cronogramaService
                        .buscarItemPorId(dados.projeto.getId(), tela.getId())
                        .bloqueadaPor())
                .isEmpty();

        UserStoryOutput reaberto = service.atualizarCriterios(dados.projeto.getId(), api.getId(), false);

        assertThat(reaberto.criteriosAtendidos()).isFalse();
        assertThat(reaberto.percentualAtual()).isEqualByComparingTo("50.00");
        assertThat(dados.epico.getProgressoConsolidado()).isEqualByComparingTo("25.00");
    }

    @Test
    void marcarCriteriosEmItemBloqueadoRecusaERestauraEstado() {
        AtividadeDevFlow api = dados.item("API-1", 5, 40, 20, 2000);
        AtividadeDevFlow tela = dados.item("UI-1", 3, 30, 10, 3000);
        dependencias.add(new Dependencia(dados.projeto, api, tela, TipoDependencia.FI, 0, true));

        assertThatThrownBy(() -> service.atualizarCriterios(dados.projeto.getId(), tela.getId(), true))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("API-1");
        assertThat(tela.isCriteriosAtendidos()).isFalse();
        assertThat(tela.obterPercentualAtual()).isEqualByComparingTo("0");
    }
}
