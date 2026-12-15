package br.com.concordia.apps.concordia.services.obra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.criacao.FabricaCronogramaObra;
import br.com.concordia.apps.concordia.services.hot.medicao.GerenciadorMedicoesObra;
import br.com.concordia.apps.concordia.services.hot.medicao.RegraFinanceiraObra;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class ObraServiceDependenciasTest {
    private static final UUID ID_OBRA = UUID.randomUUID();

    private ProjetoObra obra;
    private AtividadeObra fundacao;
    private AtividadeObra estrutura;
    private AtividadeObra alvenaria;
    private AtividadeObra drenagem;
    private final List<Dependencia> dependencias = new ArrayList<>();
    private CronogramaObraService cronogramaService;
    private ObraService obraService;

    @BeforeEach
    void setUp() {
        obra = new ProjetoObra("Obra teste", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        ReflectionTestUtils.setField(obra, "id", ID_OBRA);
        fundacao = etapa("2.1", "FUNDAÇÃO", 1000.0);
        estrutura = etapa("3.1", "SUPERESTRUTURA", 2000.0);
        alvenaria = etapa("4.1", "ALVENARIA", 3000.0);
        drenagem = etapa("5.1", "DRENAGEM EXTERNA", 4000.0);

        ObraServiceDependenciasTest.ObraRepositoryFake obraRepository = new ObraRepositoryFake();
        ObraServiceDependenciasTest.DependenciaRepositoryFake dependenciaRepository = new DependenciaRepositoryFake();
        IEmpresaRepository empresaRepository = Mockito.mock(IEmpresaRepository.class);
        RegraFinanceiraObra regraProgresso = new RegraFinanceiraObra();
        GerenciadorCronograma<ProjetoObra, AtividadeObra, ObraInput, EtapaInput> cronograma =
                new GerenciadorCronograma<>(
                        new FabricaCronogramaObra(empresaRepository), obraRepository, dependenciaRepository);

        GerenciadorMedicoesObra gerenciadorMedicoes = new GerenciadorMedicoesObra(
                regraProgresso, new GerenciadorDependencias(dependenciaRepository), obraRepository);

        cronogramaService = new CronogramaObraService(
                obraRepository,
                empresaRepository,
                Mockito.mock(IObraMapper.class),
                dependenciaRepository,
                regraProgresso,
                cronograma);
        obraService = new ObraService(cronogramaService, cronograma, gerenciadorMedicoes, null, null);
    }

    private AtividadeObra etapa(String codigo, String nome, double posicao) {
        AtividadeObra item = new AtividadeObra(obra, nome, nome, null, posicao, null, null);
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        item.atualizarDadosOrcamento(
                nome, codigo, "SINAPI", "1", null, "MACRO", "m²", BigDecimal.ONE, null, null, null, BigDecimal.TEN);
        obra.adicionarCronograma(item, null);
        return item;
    }

    private DependenciaOutput vincular(AtividadeObra predecessora, AtividadeObra sucessora, TipoDependencia tipo) {
        return cronogramaService.criarDependencia(
                ID_OBRA, new DependenciaInput(predecessora.getId(), sucessora.getId(), tipo, null, null));
    }

    private EtapaOutput etapaListada(AtividadeObra etapa) {
        return cronogramaService.listarEtapas(ID_OBRA).stream()
                .filter(output -> output.id().equals(etapa.getId()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void criaVinculoComPadroesFimInicioObrigatorio() {
        DependenciaOutput criada = vincular(fundacao, estrutura, null);

        assertThat(criada.tipo()).isEqualTo(TipoDependencia.FI);
        assertThat(criada.desfasamentoDias()).isZero();
        assertThat(criada.obrigatoria()).isTrue();
        assertThat(criada.satisfeita()).isFalse();
        assertThat(criada.predecessora().codigoEap()).isEqualTo("2.1");
        assertThat(cronogramaService.listarDependencias(ID_OBRA)).hasSize(1);
    }

    @Test
    void recusaCicloInformandoOCaminho() {
        vincular(fundacao, estrutura, TipoDependencia.FI);
        vincular(estrutura, alvenaria, TipoDependencia.FI);

        assertThatThrownBy(() -> vincular(alvenaria, fundacao, TipoDependencia.II))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("ciclo no cronograma (4.1 → 2.1 → 3.1 → 4.1)");
        assertThat(dependencias).hasSize(2);
    }

    @Test
    void recusaVinculoDuplicadoEAutoDependencia() {
        vincular(fundacao, estrutura, TipoDependencia.FI);

        assertThatThrownBy(() -> vincular(fundacao, estrutura, TipoDependencia.II))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um vínculo em que 3.1 depende de 2.1.");
        assertThatThrownBy(() -> vincular(fundacao, fundacao, TipoDependencia.FI))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recusaEtapaDeOutraObra() {
        DependenciaInput input = new DependenciaInput(fundacao.getId(), UUID.randomUUID(), TipoDependencia.FI, 0, true);

        assertThatThrownBy(() -> cronogramaService.criarDependencia(ID_OBRA, input))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void recusaDesfasamentoForaDoLimite() {
        DependenciaInput input =
                new DependenciaInput(fundacao.getId(), estrutura.getId(), TipoDependencia.FI, 400, true);

        assertThatThrownBy(() -> cronogramaService.criarDependencia(ID_OBRA, input))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void atualizaERemoveVinculo() {
        DependenciaOutput criada = vincular(fundacao, estrutura, TipoDependencia.FI);

        DependenciaOutput atualizada = cronogramaService.atualizarDependencia(
                ID_OBRA, criada.id(), new DependenciaInput(null, null, TipoDependencia.II, -2, false));
        assertThat(atualizada.tipo()).isEqualTo(TipoDependencia.II);
        assertThat(atualizada.desfasamentoDias()).isEqualTo(-2);
        assertThat(atualizada.obrigatoria()).isFalse();

        cronogramaService.removerDependencia(ID_OBRA, criada.id());
        assertThat(cronogramaService.listarDependencias(ID_OBRA)).isEmpty();
    }

    @Test
    void bloqueiaSucessoraAteAPredecessoraConcluir() {
        vincular(fundacao, estrutura, TipoDependencia.FI);

        EtapaOutput bloqueada = etapaListada(estrutura);
        assertThat(bloqueada.bloqueada()).isTrue();
        assertThat(bloqueada.predecessoras()).singleElement().satisfies(v -> {
            assertThat(v.codigoEap()).isEqualTo("2.1");
            assertThat(v.satisfeita()).isFalse();
        });
        assertThat(etapaListada(fundacao).sucessoras()).hasSize(1);
        assertThat(etapaListada(drenagem).bloqueada()).isFalse();

        fundacao.registrarMedicao(new BigDecimal("100"), BigDecimal.ONE, null, null, null);
        assertThat(etapaListada(estrutura).bloqueada()).isFalse();
    }

    @Test
    void inicioInicioLiberaQuandoAPredecessoraComeca() {
        vincular(alvenaria, drenagem, TipoDependencia.II);
        assertThat(etapaListada(drenagem).bloqueada()).isTrue();

        alvenaria.registrarMedicao(new BigDecimal("10"), BigDecimal.ONE, null, null, null);
        assertThat(etapaListada(drenagem).bloqueada()).isFalse();
    }

    @Test
    void vinculoNaoObrigatorioNaoBloqueia() {
        DependenciaOutput criada = vincular(fundacao, estrutura, TipoDependencia.FI);
        cronogramaService.atualizarDependencia(
                ID_OBRA, criada.id(), new DependenciaInput(null, null, null, null, false));

        assertThat(etapaListada(estrutura).bloqueada()).isFalse();
    }

    @Test
    void recusaMedicaoDeEtapaBloqueada() {
        vincular(fundacao, estrutura, TipoDependencia.FI);
        MedicaoInput medicao = new MedicaoInput(new BigDecimal("30"), new BigDecimal("0.3"), null, null, null);

        assertThatThrownBy(() -> obraService.registrarMedicao(ID_OBRA, estrutura.getId(), medicao))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("os serviços 2.1 precisam terminar antes");
    }

    @Test
    void calculaPesoPercentualDaEtapa() {
        assertThat(etapaListada(fundacao).pesoPercentual()).isEqualByComparingTo("25");
    }

    private class ObraRepositoryFake implements IObraRepository {
        @Override
        public ProjetoObra save(ProjetoObra o) {
            return o;
        }

        @Override
        public Optional<ProjetoObra> findById(UUID id) {
            return ID_OBRA.equals(id) ? Optional.of(obra) : Optional.empty();
        }

        @Override
        public List<ProjetoObra> findAll() {
            return List.of(obra);
        }

        @Override
        public boolean existsById(UUID id) {
            return ID_OBRA.equals(id);
        }

        @Override
        public void deleteById(UUID id) {}
    }

    private class DependenciaRepositoryFake implements IDependenciaRepository {
        @Override
        public Dependencia save(Dependencia dependencia) {
            if (dependencia.getId() == null) {
                ReflectionTestUtils.setField(dependencia, "id", UUID.randomUUID());
                dependencias.add(dependencia);
            }
            return dependencia;
        }

        @Override
        public List<Dependencia> findByProjetoId(UUID projetoId) {
            return List.copyOf(dependencias);
        }

        @Override
        public Optional<Dependencia> findById(UUID id) {
            return dependencias.stream().filter(d -> d.getId().equals(id)).findFirst();
        }

        @Override
        public void delete(Dependencia dependencia) {
            dependencias.remove(dependencia);
        }
    }
}
