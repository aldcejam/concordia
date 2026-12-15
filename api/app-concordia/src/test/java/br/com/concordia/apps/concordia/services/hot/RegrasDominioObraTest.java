package br.com.concordia.apps.concordia.services.hot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.port.IIaReprogramacaoClient;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.medicao.GerenciadorMedicoesObra;
import br.com.concordia.apps.concordia.services.hot.medicao.RegraFinanceiraObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.RecomendacaoCanteiroObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class RegrasDominioObraTest {

    private ProjetoObra obra;
    private IDependenciaRepository dependenciaRepository;
    private GerenciadorMedicoesObra medicoes;
    private VerificadorAtrasosObra verificador;
    private final RegraFinanceiraObra regra = new RegraFinanceiraObra();

    @BeforeEach
    void setUp() {
        obra = new ProjetoObra("Residencial", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        ReflectionTestUtils.setField(obra, "id", UUID.randomUUID());
        IObraRepository repository = Mockito.mock(IObraRepository.class);
        Mockito.when(repository.findById(obra.getId())).thenReturn(Optional.of(obra));
        dependenciaRepository = Mockito.mock(IDependenciaRepository.class);
        Mockito.when(dependenciaRepository.findByProjetoId(obra.getId())).thenReturn(List.of());
        GerenciadorDependencias dependencias = new GerenciadorDependencias(dependenciaRepository);
        medicoes = new GerenciadorMedicoesObra(regra, dependencias, repository);
        verificador = new VerificadorAtrasosObra(
                new RecomendacaoCanteiroObra(Mockito.mock(IIaReprogramacaoClient.class)), dependencias, repository);
    }

    private AtividadeObra etapa(String codigo, BigDecimal quantidadeOrcada, double posicao) {
        AtividadeObra etapa =
                new AtividadeObra(obra, "Serviço " + codigo, "Serviço " + codigo, null, posicao, null, null);
        ReflectionTestUtils.setField(etapa, "id", UUID.randomUUID());
        etapa.atualizarDadosOrcamento(
                "Serviço " + codigo,
                codigo,
                null,
                null,
                null,
                null,
                "m²",
                quantidadeOrcada,
                null,
                null,
                null,
                new BigDecimal("1000"));
        obra.adicionarCronograma(etapa, null);
        return etapa;
    }

    private static MedicaoInput medicao(String percentual, String quantidade) {
        return new MedicaoInput(
                percentual == null ? null : new BigDecimal(percentual), new BigDecimal(quantidade), null, null, null);
    }

    @Test
    void oAvancoFisicoSaiDaQuantidadeMedidaSobreAOrcada() {
        AtividadeObra reboco = etapa("1.1", new BigDecimal("200"), 1000);

        assertThat(regra.calcularPercentual(reboco, medicao(null, "50"))).isEqualByComparingTo("25");
        regra.validarMedicao(reboco, medicao("25.5", "50"));
        assertThatThrownBy(() -> regra.validarMedicao(reboco, medicao("60", "50")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("não confere com a quantidade medida: 50 de 200 m² são 25%");
    }

    @Test
    void aceitaAteVinteECincoPorCentoAlemDoOrcadoEOAvancoParaEmCem() {
        AtividadeObra reboco = etapa("1.1", new BigDecimal("200"), 1000);

        regra.validarMedicao(reboco, medicao(null, "250"));
        assertThat(regra.calcularPercentual(reboco, medicao(null, "250"))).isEqualByComparingTo("100");
        assertThatThrownBy(() -> regra.validarMedicao(reboco, medicao(null, "251")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("termo aditivo");
    }

    @Test
    void aMedicaoEAcumuladaENaoRegride() {
        AtividadeObra reboco = etapa("1.1", new BigDecimal("200"), 1000);
        medicoes.registrarMedicao(obra.getId(), reboco.getId(), medicao(null, "80"));

        assertThatThrownBy(() -> medicoes.registrarMedicao(obra.getId(), reboco.getId(), medicao(null, "60")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("acumulada");
    }

    @Test
    void semQuantidadeOrcadaValeOPercentualInformado() {
        AtividadeObra limpeza = etapa("1.2", null, 2000);

        assertThat(regra.calcularPercentual(limpeza, medicao("40", "3"))).isEqualByComparingTo("40");
        assertThatThrownBy(() -> regra.validarMedicao(limpeza, medicao(null, "3")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("informe o percentual");
    }

    @Test
    void ficaAtrasadaQuandoOAvancoFicaAbaixoDoPrevistoParaOPrazoDecorrido() {
        AtividadeObra alvenaria = etapa("2.1", new BigDecimal("100"), 1000);
        ReflectionTestUtils.setField(alvenaria, "inicio", OffsetDateTime.now().minusDays(6));
        ReflectionTestUtils.setField(alvenaria, "prazoEsperadoDias", 10);

        ComprovanteMedicao atrasada = medicoes.registrarMedicao(obra.getId(), alvenaria.getId(), medicao(null, "30"));
        assertThat(atrasada.atrasada())
                .as("60%% do prazo decorrido e só 30%% medido")
                .isTrue();

        ComprovanteMedicao emDia = medicoes.registrarMedicao(obra.getId(), alvenaria.getId(), medicao(null, "55"));
        assertThat(emDia.atrasada())
                .as("55%% medido está dentro da tolerância de 10 pontos")
                .isFalse();
    }

    @Test
    void semDiasInformadosEstimaOAtrasoPeloPrazoDaEtapa() {
        AtividadeObra fundacao = etapa("1.1", new BigDecimal("100"), 1000);
        ReflectionTestUtils.setField(fundacao, "inicio", OffsetDateTime.now().minusDays(15));
        ReflectionTestUtils.setField(fundacao, "prazoEsperadoDias", 10);
        etapa("1.2", new BigDecimal("100"), 2000);

        PlanoReprogramacao plano =
                verificador.analisarAtraso(obra.getId(), new SugestaoAtrasoInput(fundacao.getId(), "Chuva", null));

        assertThat(plano.diasAtraso()).isEqualTo(5);
    }

    @Test
    void naoAdiantaEtapaQueJaComecou() {
        AtividadeObra fundacao = etapa("1.1", new BigDecimal("100"), 1000);
        AtividadeObra pintura = etapa("1.2", new BigDecimal("100"), 2000);
        AtividadeObra muro = etapa("1.3", new BigDecimal("100"), 3000);
        pintura.registrarMedicao(new BigDecimal("10"), BigDecimal.TEN, null, null, null);

        assertThatThrownBy(() -> verificador.aplicarAdiantamento(obra.getId(), fundacao.getId(), pintura.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("já está em execução");
        verificador.aplicarAdiantamento(obra.getId(), fundacao.getId(), muro.getId());
        assertThat(muro.getPosicao()).isBetween(1000.0, 2000.0);
    }

    @Test
    void naoAdiantaEtapaDependenteDaAtrasadaOuComPredecessoraPendente() {
        AtividadeObra fundacao = etapa("1.1", new BigDecimal("100"), 1000);
        AtividadeObra estrutura = etapa("1.2", new BigDecimal("100"), 2000);
        AtividadeObra cobertura = etapa("1.3", new BigDecimal("100"), 3000);
        AtividadeObra muro = etapa("1.4", new BigDecimal("100"), 4000);
        AtividadeObra pinturaMuro = etapa("1.5", new BigDecimal("100"), 5000);
        Mockito.when(dependenciaRepository.findByProjetoId(obra.getId()))
                .thenReturn(List.of(
                        new Dependencia(obra, fundacao, estrutura, TipoDependencia.FI, 0, true),
                        new Dependencia(obra, estrutura, cobertura, TipoDependencia.FI, 0, true),
                        new Dependencia(obra, muro, pinturaMuro, TipoDependencia.FI, 0, true)));

        assertThatThrownBy(() -> verificador.aplicarAdiantamento(obra.getId(), fundacao.getId(), estrutura.getId()))
                .isInstanceOf(ConflitoException.class);
        assertThatThrownBy(() -> verificador.aplicarAdiantamento(obra.getId(), fundacao.getId(), cobertura.getId()))
                .isInstanceOf(ConflitoException.class);
        assertThatThrownBy(() -> verificador.aplicarAdiantamento(obra.getId(), fundacao.getId(), pinturaMuro.getId()))
                .isInstanceOf(ConflitoException.class);
    }
}
