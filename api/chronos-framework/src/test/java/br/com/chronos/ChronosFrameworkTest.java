package br.com.chronos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.importacao.ImportadorCronograma;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.VerificadorAtrasosERecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class ChronosFrameworkTest {

    @Test
    void agrupamentoCalculaMediaPonderadaEPropagaAvancoAscendente() {
        Projeto projeto = new Projeto("Projeto Composite") {};
        Agrupamento macro = new Agrupamento(projeto, "Macro", "1", null, 1000.0) {};
        Agrupamento sub = new Agrupamento(projeto, "Sub", "1.1", macro, 2000.0) {};
        projeto.adicionarCronograma(macro, null);
        projeto.adicionarCronograma(sub, macro);

        ChronosFrameworkTest.AtividadePonderada e1 =
                novaAtividadeComPeso(projeto, "Atividade 1", sub, 3000.0, new BigDecimal("75"));
        ChronosFrameworkTest.AtividadePonderada e2 =
                novaAtividadeComPeso(projeto, "Atividade 2", sub, 4000.0, new BigDecimal("25"));
        projeto.adicionarCronograma(e1, sub);
        projeto.adicionarCronograma(e2, sub);

        e1.registrarMedicao(new BigDecimal("100"), BigDecimal.ONE, null, null, null);
        e2.registrarMedicao(new BigDecimal("20"), BigDecimal.ONE, null, null, null);

        IRegraCalculoProgresso<AtividadePonderada> regra = new IRegraCalculoProgresso<>() {
            @Override
            public void validarMedicao(AtividadePonderada r, MedicaoInput m) {}

            @Override
            public BigDecimal calcularPercentual(AtividadePonderada r, MedicaoInput m) {
                return m.percentualExecutado();
            }

            @Override
            public BigDecimal calcularPeso(AtividadePonderada r, Projeto p) {
                return r.peso;
            }
        };

        e1.propagarAvanco(regra);

        // (100 * 75 + 20 * 25) / 100 = 80.0000
        assertThat(sub.getProgressoConsolidado()).isEqualByComparingTo("80.0000");
        assertThat(macro.getProgressoConsolidado()).isEqualByComparingTo("80.0000");
        assertThat(projeto.calcularProgressoGlobal(regra)).isEqualByComparingTo("80.0000");
    }

    @Test
    void gerenciadorMedicoesComStrategyFakeExecutaInversaoDeControleEHook() {
        UUID projetoId = UUID.randomUUID();
        UUID atividadeId = UUID.randomUUID();
        Projeto projeto = new Projeto("Projeto Genérico") {};
        ReflectionTestUtils.setField(projeto, "id", projetoId);

        Atividade atividade = new Atividade(
                projeto,
                "Capítulo 1",
                "Capítulo 1",
                null,
                1000.0,
                OffsetDateTime.now().minusDays(10),
                5) {};
        ReflectionTestUtils.setField(atividade, "id", atividadeId);
        projeto.adicionarCronograma(atividade, null);

        IRegraCalculoProgresso<Atividade> regraFake = new IRegraCalculoProgresso<>() {
            @Override
            public void validarMedicao(Atividade r, MedicaoInput m) {}

            @Override
            public BigDecimal calcularPercentual(Atividade r, MedicaoInput m) {
                return m.quantidadeExecutada().multiply(BigDecimal.TEN);
            }

            @Override
            public BigDecimal calcularPeso(Atividade r, Projeto p) {
                return BigDecimal.valueOf(100);
            }
        };

        AtomicBoolean hookChamado = new AtomicBoolean(false);
        AtomicBoolean salvou = new AtomicBoolean(false);
        GerenciadorMedicoes<Projeto, Atividade> gerenciador =
                new GerenciadorMedicoes<>(
                        regraFake,
                        new GerenciadorDependencias(Mockito.mock(IDependenciaRepository.class)),
                        repositorioEmMemoria(projeto, salvou)) {
                    @Override
                    protected String mensagemBloqueio(Atividade r, List<String> pendentes) {
                        return "Bloqueada por " + String.join(", ", pendentes);
                    }

                    @Override
                    protected boolean detectarAtraso(Atividade r, OffsetDateTime referencia) {
                        return r.estaAtrasada(referencia);
                    }

                    @Override
                    protected void aoDetectarAtraso(Atividade r, Medicao m) {
                        hookChamado.set(true);
                    }
                };

        ComprovanteMedicao comprovante = gerenciador.registrarMedicao(
                projetoId, atividadeId, new MedicaoInput(BigDecimal.ZERO, new BigDecimal("4"), null, "Atraso", 2));

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("40");
        assertThat(comprovante.atrasada()).isTrue();
        assertThat(salvou).isTrue();
        assertThat(hookChamado).isTrue();
    }

    @Test
    void importadorExecutaOsPassosNaOrdemDoNucleo() {
        List<String> passos = new ArrayList<>();
        Projeto produto = new Projeto("Produto") {};
        ImportadorCronograma<Projeto> importador = new ImportadorCronograma<>() {
            @Override
            protected Projeto criarProjeto() {
                passos.add("cabecalho");
                return produto;
            }

            @Override
            protected void montarArvore(Projeto projeto) {
                passos.add("arvore");
            }

            @Override
            protected void montarDependencias(Projeto projeto) {
                passos.add("dependencias");
            }
        };

        Projeto resultado = importador.importar();

        assertThat(resultado).isSameAs(produto);
        assertThat(passos).containsExactly("cabecalho", "arvore", "dependencias");
    }

    @Test
    void importadorSemDependenciasUsaOHookVazio() {
        Projeto produto = new Projeto("Produto") {};
        ImportadorCronograma<Projeto> importador = new ImportadorCronograma<>() {
            @Override
            protected Projeto criarProjeto() {
                return produto;
            }

            @Override
            protected void montarArvore(Projeto projeto) {}
        };

        assertThat(importador.importar()).isSameAs(produto);
    }

    @Test
    void estaIniciadaUnificaCriterioDePercentualOuQuantidadeExecutada() {
        Projeto projeto = new Projeto("Projeto") {};
        Atividade semMedicao = novaAtividadeSimples(projeto, "A1", "Atividade 1", 1000.0);
        Atividade medicaoZerada = novaAtividadeSimples(projeto, "A2", "Atividade 2", 2000.0);
        Atividade soQuantidade = novaAtividadeSimples(projeto, "A3", "Atividade 3", 3000.0);
        Atividade soPercentual = novaAtividadeSimples(projeto, "A4", "Atividade 4", 4000.0);

        medicaoZerada.registrarMedicao(BigDecimal.ZERO, BigDecimal.ZERO, "Observação", null, null);
        soQuantidade.registrarMedicao(BigDecimal.ZERO, new BigDecimal("3"), null, null, null);
        soPercentual.registrarMedicao(new BigDecimal("25"), BigDecimal.ZERO, null, null, null);

        assertThat(semMedicao.estaIniciada()).isFalse();
        assertThat(medicaoZerada.estaIniciada()).isFalse();
        assertThat(soQuantidade.estaIniciada()).isTrue();
        assertThat(soPercentual.estaIniciada()).isTrue();
    }

    @Test
    void adiantamentoExigeCandidataIndependenteENaoIniciada() {
        UUID projetoId = UUID.randomUUID();
        Projeto projeto = new Projeto("Projeto Reprogramação") {};
        ReflectionTestUtils.setField(projeto, "id", projetoId);

        Atividade atrasada = novaAtividadeSimples(projeto, "A1", "Atrasada", 1000.0);
        Atividade dependenteDireta = novaAtividadeSimples(projeto, "A2", "Dependente direta", 2000.0);
        Atividade dependenteIndireta = novaAtividadeSimples(projeto, "A3", "Dependente indireta", 3000.0);
        Atividade predecessoraExterna = novaAtividadeSimples(projeto, "A4", "Predecessora externa", 4000.0);
        Atividade bloqueadaPorExterna = novaAtividadeSimples(projeto, "A5", "Bloqueada externa", 5000.0);
        Atividade iniciadaSoPorQuantidade = novaAtividadeSimples(projeto, "A6", "Rascunho iniciado", 6000.0);
        Atividade candidataLivre = novaAtividadeSimples(projeto, "A7", "Candidata livre", 7000.0);

        iniciadaSoPorQuantidade.registrarMedicao(BigDecimal.ZERO, new BigDecimal("2"), null, null, null);

        IDependenciaRepository dependenciaRepository = Mockito.mock(IDependenciaRepository.class);
        Mockito.when(dependenciaRepository.findByProjetoId(projetoId))
                .thenReturn(List.of(
                        new Dependencia(projeto, atrasada, dependenteDireta, TipoDependencia.FI, 0, true),
                        new Dependencia(projeto, dependenteDireta, dependenteIndireta, TipoDependencia.FI, 0, true),
                        new Dependencia(
                                projeto, predecessoraExterna, bloqueadaPorExterna, TipoDependencia.FI, 0, true)));

        GerenciadorDependencias gerenciadorDependencias = new GerenciadorDependencias(dependenciaRepository);
        assertThat(gerenciadorDependencias.buscarCandidatasIndependentes(atrasada))
                .containsExactly(predecessoraExterna, candidataLivre);

        IRegraRecomendacaoAdiantamento<Atividade> regraRecomendacao =
                (atr, livres, ctx) -> new ResultadoRecomendacao("ok", List.of());
        AtomicBoolean salvou = new AtomicBoolean(false);
        VerificadorAtrasosERecomendacao<Projeto, Atividade, String> verificador =
                new VerificadorAtrasosERecomendacao<>(
                        regraRecomendacao, gerenciadorDependencias, repositorioEmMemoria(projeto, salvou)) {
                    @Override
                    protected ContextoAtraso montarContexto(Projeto p, String input) {
                        return new ContextoAtraso(atrasada.getId(), input, 3);
                    }
                };

        assertThatThrownBy(() -> verificador.aplicarAdiantamento(projetoId, atrasada.getId(), atrasada.getId()))
                .isInstanceOf(ConflitoException.class);
        assertThatThrownBy(() -> verificador.aplicarAdiantamento(projetoId, atrasada.getId(), dependenteDireta.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("A2");
        assertThatThrownBy(
                        () -> verificador.aplicarAdiantamento(projetoId, atrasada.getId(), dependenteIndireta.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("A3");
        assertThatThrownBy(
                        () -> verificador.aplicarAdiantamento(projetoId, atrasada.getId(), bloqueadaPorExterna.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("A5");
        assertThatThrownBy(() ->
                        verificador.aplicarAdiantamento(projetoId, atrasada.getId(), iniciadaSoPorQuantidade.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("já está em execução");
        assertThat(salvou).isFalse();

        verificador.aplicarAdiantamento(projetoId, atrasada.getId(), candidataLivre.getId());
        assertThat(candidataLivre.getPosicao()).isEqualTo(1500.0);
        assertThat(salvou).isTrue();
    }

    @Test
    void frameworkChronosNaoDependeDasAplicacoes() throws IOException {
        Path chronosRoot = Path.of("src/main/java/br/com/chronos");
        assertThat(chronosRoot).exists();
        Pattern importDoProjeto = java.util.regex.Pattern.compile("(?m)^import\\s+(static\\s+)?(br\\.com\\.[\\w.]+)");
        try (Stream<Path> paths = Files.walk(chronosRoot)) {
            List<Path> arquivosJava =
                    paths.filter(p -> p.toString().endsWith(".java")).toList();
            assertThat(arquivosJava).isNotEmpty();
            for (Path arquivo : arquivosJava) {
                String conteudo = Files.readString(arquivo);
                assertThat(conteudo)
                        .as("Arquivo do framework %s deve declarar um pacote br.com.chronos", arquivo)
                        .containsPattern("(?m)^package\\s+br\\.com\\.chronos(\\.|;)");
                Matcher m = importDoProjeto.matcher(conteudo);
                while (m.find()) {
                    assertThat(m.group(2))
                            .as("Arquivo do framework %s só pode importar o próprio framework", arquivo)
                            .startsWith("br.com.chronos.");
                }
            }
        }
    }

    @Test
    void hierarquiaDoCronogramaNoFrameworkSoTemClassesAbstratas() throws IOException {
        Path chronosRoot = Path.of("src/main/java/br/com/chronos");
        Pattern heranca =
                java.util.regex.Pattern.compile("class\\s+(\\w+)\\s+extends\\s+(Cronograma|Agrupamento|Atividade)\\b");
        try (Stream<Path> paths = Files.walk(chronosRoot)) {
            for (Path arquivo :
                    paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                String conteudo = Files.readString(arquivo);
                Matcher m = heranca.matcher(conteudo);
                while (m.find()) {
                    assertThat(conteudo)
                            .as(
                                    "%s estende %s: no framework, a hierarquia do Composite só pode ter classes abstratas;"
                                            + " a concreta fica na aplicação",
                                    m.group(1), m.group(2))
                            .containsPattern("abstract\\s+class\\s+" + m.group(1) + "\\b");
                }
            }
        }
    }

    private static IRepositorioProjeto<Projeto> repositorioEmMemoria(Projeto projeto, AtomicBoolean salvou) {
        return new IRepositorioProjeto<>() {
            @Override
            public Optional<Projeto> findById(UUID id) {
                return Optional.of(projeto);
            }

            @Override
            public Projeto save(Projeto p) {
                salvou.set(true);
                return p;
            }
        };
    }

    private static Atividade novaAtividadeSimples(Projeto projeto, String codigo, String nome, Double posicao) {
        Atividade atividade = new Atividade(projeto, nome, nome, null, posicao, null, 5) {};
        ReflectionTestUtils.setField(atividade, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(atividade, "codigo", codigo);
        projeto.adicionarCronograma(atividade, null);
        return atividade;
    }

    private static AtividadePonderada novaAtividadeComPeso(
            Projeto projeto, String nome, Agrupamento pai, Double posicao, BigDecimal peso) {
        return new AtividadePonderada(projeto, nome, pai, posicao, peso);
    }

    private static final class AtividadePonderada extends Atividade {
        private final BigDecimal peso;

        private AtividadePonderada(Projeto projeto, String nome, Agrupamento pai, Double posicao, BigDecimal peso) {
            super(projeto, nome, nome, pai, posicao, null, 5);
            this.peso = peso;
        }
    }
}
