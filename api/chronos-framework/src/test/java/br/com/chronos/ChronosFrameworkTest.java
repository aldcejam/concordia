package br.com.chronos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.importacao.ImportadorCronograma;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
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
                        regraFake, new GerenciadorDependencias(Mockito.mock(IDependenciaRepository.class))) {
                    @Override
                    protected Projeto carregarProjeto(UUID id) {
                        return projeto;
                    }

                    @Override
                    protected void salvarProjeto(Projeto p) {
                        salvou.set(true);
                    }

                    @Override
                    protected boolean iniciaExecucao(Atividade r, MedicaoInput m, BigDecimal percentual) {
                        return percentual.signum() > 0;
                    }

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
