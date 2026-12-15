package br.com.chronos.services.frozen.criacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.criacao.IFabricaCronograma;
import br.com.chronos.services.hot.importacao.ImportadorCronograma;
import jakarta.annotation.Nullable;
import jakarta.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Regra de dependência do frozen spot: a mesma para todas as aplicações. */
class GerenciadorCronogramaDependenciasTest {

    private final List<Dependencia> dependencias = new ArrayList<>();
    private GerenciadorCronograma<Projeto, GrupoSimples, Atividade, Object, Object> cronograma;
    private Projeto projeto;
    private Atividade fundacao;
    private Atividade estrutura;
    private Atividade alvenaria;

    @BeforeEach
    void setUp() {
        projeto = new Projeto("Projeto") {};
        ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
        fundacao = atividade("Fundação");
        estrutura = atividade("Estrutura");
        alvenaria = atividade("Alvenaria");
        cronograma = new GerenciadorCronograma<>(
                new FabricaFake(), new ProjetoRepositoryFake(), new DependenciaRepositoryFake());
    }

    @Test
    void exigeFabricaRepositorioEDependencias() {
        FabricaFake fabrica = new FabricaFake();
        ProjetoRepositoryFake projetos = new ProjetoRepositoryFake();
        DependenciaRepositoryFake vinculos = new DependenciaRepositoryFake();

        assertThatThrownBy(() -> new GerenciadorCronograma<>(null, projetos, vinculos))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("fábrica");
        assertThatThrownBy(() -> new GerenciadorCronograma<>(fabrica, null, vinculos))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("repositório de projetos");
        assertThatThrownBy(() -> new GerenciadorCronograma<>(fabrica, projetos, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("repositório de dependências");
    }

    @Test
    void criarGrupoDevolveOAgrupamentoDaAplicacaoSemConversao() {
        GrupoSimples grupo = cronograma.criarGrupo(projeto.getId(), "Fundações", "1", null, 500.0);

        assertThat(grupo.getCodigo()).isEqualTo("1");
        assertThat(projeto.getCronogramas()).contains(grupo);
    }

    @Test
    void cadastraComOsPadroesDoNucleo() {
        Dependencia dependencia = cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, null, null);

        assertThat(dependencia.getTipo()).isEqualTo(TipoDependencia.FI);
        assertThat(dependencia.getDesfasamentoDias()).isZero();
        assertThat(dependencia.isObrigatoria()).isTrue();
        assertThat(cronograma.listarDependencias(projeto.getId())).containsExactly(dependencia);
    }

    @Test
    void recusaAutodependenciaDuplicataECiclo() {
        cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, null, null);
        cronograma.cadastrarDependencia(projeto, estrutura, alvenaria, null, null, null);

        assertThatThrownBy(() -> cronograma.cadastrarDependencia(projeto, fundacao, fundacao, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, null, null))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um vínculo em que Estrutura depende de Fundação.");
        assertThatThrownBy(() -> cronograma.cadastrarDependencia(projeto, alvenaria, fundacao, null, null, null))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("ciclo no cronograma (Alvenaria → Fundação → Estrutura → Alvenaria)");
        assertThat(dependencias).hasSize(2);
    }

    @Test
    void limitaODesfasamento() {
        int limite = GerenciadorCronograma.DESFASAMENTO_MAXIMO_DIAS;

        assertThatThrownBy(() -> cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, limite + 1, null))
                .isInstanceOf(IllegalArgumentException.class);
        Dependencia dependencia = cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, -limite, null);
        assertThat(dependencia.getDesfasamentoDias()).isEqualTo(-limite);
    }

    @Test
    void atualizaSoOQueVierPreenchidoERemove() {
        Dependencia dependencia = cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, 2, null);

        cronograma.atualizarDependencia(projeto.getId(), dependencia.getId(), TipoDependencia.II, null, false);

        assertThat(dependencia.getTipo()).isEqualTo(TipoDependencia.II);
        assertThat(dependencia.getDesfasamentoDias()).isEqualTo(2);
        assertThat(dependencia.isObrigatoria()).isFalse();

        cronograma.removerDependencia(projeto.getId(), dependencia.getId());
        assertThat(dependencias).isEmpty();
    }

    @Test
    void naoEncontraDependenciaDeOutroProjeto() {
        Dependencia dependencia = cronograma.cadastrarDependencia(projeto, fundacao, estrutura, null, null, null);

        assertThatThrownBy(() -> cronograma.buscarDependencia(UUID.randomUUID(), dependencia.getId()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void importacaoGravaOProjetoEOsVinculosPeloNucleo() {
        Projeto importado =
                cronograma.importar(importador(new String[][] {{"Fundação", "Estrutura"}, {"Estrutura", "Alvenaria"}}));

        assertThat(importado).isSameAs(projeto);
        assertThat(dependencias).hasSize(2);
        assertThat(dependencias).allSatisfy(d -> assertThat(d.getTipo()).isEqualTo(TipoDependencia.FI));
    }

    @Test
    void importacaoComCicloEhRecusadaPelaMesmaRegraDoCadastro() {
        ImportadorCronograma<Projeto> importador =
                importador(new String[][] {{"Fundação", "Estrutura"}, {"Estrutura", "Fundação"}});

        assertThatThrownBy(() -> cronograma.importar(importador))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("ciclo no cronograma");
    }

    private ImportadorCronograma<Projeto> importador(String[][] pares) {
        return new ImportadorCronograma<>() {
            @Override
            protected Projeto criarProjeto() {
                return projeto;
            }

            @Override
            protected void montarArvore(Projeto alvo) {}

            @Override
            protected void montarDependencias(Projeto alvo) {
                for (String[] par : pares) {
                    vincular(porNome(par[0]), porNome(par[1]));
                }
            }
        };
    }

    private Atividade porNome(String nome) {
        return projeto.listarAtividades().stream()
                .filter(a -> a.getNome().equals(nome))
                .findFirst()
                .orElseThrow();
    }

    private Atividade atividade(String nome) {
        Atividade atividade = new AtividadeSimples(projeto, nome);
        ReflectionTestUtils.setField(atividade, "id", UUID.randomUUID());
        projeto.adicionarCronograma(atividade, null);
        return atividade;
    }

    private static final class AtividadeSimples extends Atividade {
        private AtividadeSimples(Projeto projeto, String nome) {
            super(projeto, nome, nome, null, null, null, null);
        }
    }

    private static final class GrupoSimples extends Agrupamento {
        private GrupoSimples(
                Projeto projeto,
                String nome,
                @Nullable String codigo,
                @Nullable Agrupamento pai,
                @Nullable Double posicao) {
            super(projeto, nome, codigo, pai, posicao);
        }
    }

    private static final class FabricaFake
            implements IFabricaCronograma<Projeto, GrupoSimples, Atividade, Object, Object> {
        @Override
        public Projeto criarProjeto(Object dados) {
            return new Projeto(dados.toString()) {};
        }

        @Override
        public Atividade criarAtividade(Projeto projeto, Object dados) {
            return new AtividadeSimples(projeto, dados.toString());
        }

        @Override
        public GrupoSimples criarGrupo(
                Projeto projeto,
                String nome,
                @Nullable String codigo,
                @Nullable Agrupamento pai,
                @Nullable Double posicao) {
            return new GrupoSimples(projeto, nome, codigo, pai, posicao);
        }
    }

    private final class ProjetoRepositoryFake implements IRepositorioProjeto<Projeto> {
        @Override
        public Optional<Projeto> findById(UUID id) {
            return projeto.getId().equals(id) ? Optional.of(projeto) : Optional.empty();
        }

        @Override
        public Projeto save(Projeto salvo) {
            return salvo;
        }
    }

    private final class DependenciaRepositoryFake implements IDependenciaRepository {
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
            return dependencias.stream()
                    .filter(d -> d.getProjeto().getId().equals(projetoId))
                    .toList();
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
