package br.com.concordia.apps.thesisflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.hot.importacao.dtos.VinculoImportado;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.hot.criacao.FabricaCronogramaThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorEstruturaTccJson;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorSumarioMarkdown;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.BlocoTccImportado;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.SecaoTccImportada;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ImportadoresTccTest {

    private static final String SUMARIO = """
            ---
            titulo: Avaliação empírica de frameworks
            autor: Marina Souza
            orientador: "Prof. Orientador"
            programa: PPgSC / DIMAp-UFRN
            ---

            ## [CAP-1] Fundamentação e revisão da literatura
            > Base conceitual e mapeamento dos estudos primários.
            ### [SEC-1.1] Fundamentação teórica | tipo=TEXTUAL | natureza=FUNDAMENTACAO | meta=18
            Conceitos de frameworks orientados a objetos.
            ### [SEC-1.2] Revisão sistemática (SLR) | tipo=TEXTUAL | natureza=SLR | meta=15 | unidade=PAGINAS

            ## [CAP-2] Metodologia e pesquisa empírica
            ### [SEC-2.1] Aprovação no comitê de ética | tipo=EMPIRICA | meta=1 | unidade=PARECER | peso=6 | comite=true
            ### [SEC-2.2] Aplicação do questionário | tipo=EMPIRICA | meta=50 | unidade=RESPOSTAS | peso=12 | dependeDe=SEC-2.1
            ### [SEC-2.3] Benchmarks no cluster | tipo=EMPIRICA | natureza=BENCHMARK_CLUSTER | meta=10 | unidade=EXECUCOES | peso=10 | cluster=true
            ### [SEC-2.4] Análise de resultados | tipo=EMPIRICA | natureza=ANALISE_RESULTADOS | meta=8 | unidade=TABELAS | peso=14 | dependeDe=SEC-2.2, SEC-2.3

            ## [CAP-3] Normalização e fechamento
            ### [SEC-3.1] ABNT e referências BibTeX | tipo=FORMATACAO | meta=10
            ### [SEC-3.2] Conclusão | meta=8 | dependeDe=SEC-2.4
            """;

    @Test
    void markdownViraBlocosSecoesEDependencias() {
        ImportadorSumarioMarkdown importador = new ImportadorSumarioMarkdown(SUMARIO);

        ProjetoThesisFlow projeto = importador.importar();

        assertThat(projeto.getDescricao()).isEqualTo("Avaliação empírica de frameworks");
        assertThat(projeto.getOrientador()).isEqualTo("Prof. Orientador");
        assertThat(projeto.getPrograma()).isEqualTo("PPgSC / DIMAp-UFRN");
        assertThat(importador.getQuantidadeBlocos()).isEqualTo(3);
        assertThat(importador.getQuantidadeSecoes()).isEqualTo(8);
        assertThat(importador.getVinculos()).hasSize(4);

        AgrupamentoThesisFlow cap1 =
                (AgrupamentoThesisFlow) projeto.getCronogramas().get(0);
        assertThat(cap1.getEmenta()).isEqualTo("Base conceitual e mapeamento dos estudos primários.");

        List<AtividadeThesisFlow> secoes = projeto.getCapitulos();
        AtividadeThesisFlow fundamentacao = secoes.get(0);
        assertThat(fundamentacao.getDescricao()).isEqualTo("Conceitos de frameworks orientados a objetos.");
        assertThat(fundamentacao.getUnidadeMedida()).isEqualTo("PAGINAS");
        assertThat(fundamentacao.getPesoEstimado()).isEqualByComparingTo("18");

        AtividadeThesisFlow comite = secoes.get(2);
        assertThat(comite.isRequerComiteEtica()).isTrue();
        assertThat(comite.getUnidadeMedida()).isEqualTo("PARECER");
        assertThat(comite.getPesoEstimado()).isEqualByComparingTo("6");
        assertThat(comite.getNatureza()).isEqualTo(NaturezaSecao.COLETA_CAMPO);

        AtividadeThesisFlow conclusao = secoes.get(7);
        assertThat(conclusao.getTipo()).isEqualTo(TipoSecaoPesquisa.TEXTUAL);
        assertThat(conclusao.getNatureza()).isEqualTo(NaturezaSecao.TEXTO_GERAL);

        VinculoImportado analiseDoQuestionario = importador.getVinculos().get(1);
        assertThat(analiseDoQuestionario.predecessora().getCodigo()).isEqualTo("SEC-2.2");
        assertThat(analiseDoQuestionario.sucessora().getCodigo()).isEqualTo("SEC-2.4");
    }

    @Test
    void jsonEMarkdownProduzemAMesmaArvore() {
        EstruturaTccImportada estrutura = new EstruturaTccImportada(
                "Avaliação empírica de frameworks",
                "Marina Souza",
                "Prof. Orientador",
                null,
                List.of(new BlocoTccImportado(
                        "CAP-1",
                        "Fundamentação",
                        null,
                        List.of(
                                secao("SEC-1", TipoSecaoPesquisa.TEXTUAL, NaturezaSecao.SLR, 15, List.of()),
                                secao("SEC-2", TipoSecaoPesquisa.FORMATACAO, null, 10, List.of("SEC-1"))))));
        ImportadorEstruturaTccJson importador = new ImportadorEstruturaTccJson(estrutura);

        ProjetoThesisFlow projeto = importador.importar();

        assertThat(projeto.getCapitulos())
                .extracting(AtividadeThesisFlow::getCodigo)
                .containsExactly("SEC-1", "SEC-2");
        assertThat(projeto.getCapitulos().get(1).getNatureza()).isEqualTo(NaturezaSecao.ABNT_BIBTEX);
        assertThat(importador.getVinculos()).hasSize(1);
    }

    @Test
    void codigoInexistenteNasDependenciasEhRecusadoPeloImportador() {
        EstruturaTccImportada estrutura = new EstruturaTccImportada(
                "TCC",
                null,
                "Orientador",
                null,
                List.of(new BlocoTccImportado(
                        "CAP-1",
                        "Bloco",
                        null,
                        List.of(secao("A", TipoSecaoPesquisa.TEXTUAL, null, 5, List.of("Z"))))));

        assertThatThrownBy(() -> new ImportadorEstruturaTccJson(estrutura).importar())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("A depende de Z, que não existe");
    }

    @Test
    void cicloNasDependenciasEhRecusadoPeloNucleoAoGravar() {
        EstruturaTccImportada estrutura = new EstruturaTccImportada(
                "TCC",
                null,
                "Orientador",
                null,
                List.of(new BlocoTccImportado(
                        "CAP-1",
                        "Bloco",
                        null,
                        List.of(
                                secao("A", TipoSecaoPesquisa.TEXTUAL, null, 5, List.of("B")),
                                secao("B", TipoSecaoPesquisa.TEXTUAL, null, 5, List.of("A"))))));

        ImportadorEstruturaTccJson importador = new ImportadorEstruturaTccJson(estrutura);
        List<Dependencia> gravadas = new ArrayList<>();
        GerenciadorCronograma<
                        ProjetoThesisFlow,
                        AgrupamentoThesisFlow,
                        AtividadeThesisFlow,
                        ProjetoPesquisaInput,
                        CapituloPesquisaInput>
                cronograma = new GerenciadorCronograma<>(
                        new FabricaCronogramaThesisFlow(),
                        new ProjetoRepositoryFake(),
                        new DependenciaRepositoryFake(gravadas));

        assertThatThrownBy(() -> cronograma.importar(importador))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("ciclo no cronograma");
        assertThat(importador.getVinculos())
                .extracting(
                        v -> v.predecessora().getCodigo() + "→" + v.sucessora().getCodigo())
                .containsExactly("B→A", "A→B");
        assertThat(gravadas).hasSize(1);
    }

    @Test
    void secaoEmPaginasNaoAceitaOutraUnidade() {
        String markdown = """
                ---
                titulo: TCC
                orientador: Orientador
                ---
                ## [CAP-1] Bloco
                ### [SEC-1] Introdução | tipo=TEXTUAL | meta=10 | unidade=CAPITULOS
                """;

        assertThatThrownBy(() -> new ImportadorSumarioMarkdown(markdown).importar())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("medida em páginas");
    }

    @Test
    void errosDoMarkdownApontamALinha() {
        String semMeta = """
                ---
                titulo: TCC
                orientador: Orientador
                ---
                ## [CAP-1] Bloco
                ### [SEC-1] Introdução | tipo=TEXTUAL
                """;
        String tipoInvalido = """
                ## [CAP-1] Bloco
                ### [SEC-1] Introdução | tipo=CAPITULO | meta=10
                """;
        String semBloco = """
                ### [SEC-1] Introdução | meta=10
                """;
        String cabecalhoAberto = """
                ---
                titulo: TCC
                ## [CAP-1] Bloco
                """;

        assertThatThrownBy(() -> new ImportadorSumarioMarkdown(semMeta).importar())
                .hasMessageContaining("linha 6")
                .hasMessageContaining("meta=");
        assertThatThrownBy(() -> new ImportadorSumarioMarkdown(tipoInvalido).importar())
                .hasMessageContaining("linha 2")
                .hasMessageContaining("TEXTUAL");
        assertThatThrownBy(() -> new ImportadorSumarioMarkdown(semBloco).importar())
                .hasMessageContaining("linha 1");
        assertThatThrownBy(() -> new ImportadorSumarioMarkdown(cabecalhoAberto).importar())
                .hasMessageContaining("cabeçalho");
    }

    @Test
    void tituloPodeVirDoCabecalhoMarkdownEOrientadorEhObrigatorio() {
        String semOrientador = """
                # Meu TCC
                ## [CAP-1] Bloco
                ### [SEC-1] Introdução | meta=10
                """;

        assertThatThrownBy(() -> new ImportadorSumarioMarkdown(semOrientador).importar())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("orientador");
    }

    private static SecaoTccImportada secao(
            String codigo, TipoSecaoPesquisa tipo, NaturezaSecao natureza, double meta, List<String> dependeDe) {
        return new SecaoTccImportada(
                codigo,
                "Seção " + codigo,
                null,
                tipo,
                natureza,
                BigDecimal.valueOf(meta),
                null,
                null,
                false,
                false,
                dependeDe);
    }

    /** Simula o JPA: o save do projeto atribui id ao projeto e a cada cronograma. */
    private static final class ProjetoRepositoryFake implements IRepositorioProjeto<ProjetoThesisFlow> {
        @Override
        public Optional<ProjetoThesisFlow> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public ProjetoThesisFlow save(ProjetoThesisFlow projeto) {
            ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
            for (Cronograma cronograma : projeto.getCronogramas()) {
                ReflectionTestUtils.setField(cronograma, "id", UUID.randomUUID());
            }
            return projeto;
        }
    }

    private record DependenciaRepositoryFake(List<Dependencia> gravadas) implements IDependenciaRepository {
        @Override
        public Dependencia save(Dependencia dependencia) {
            gravadas.add(dependencia);
            return dependencia;
        }

        @Override
        public List<Dependencia> findByProjetoId(UUID projetoId) {
            return List.copyOf(gravadas);
        }

        @Override
        public Optional<Dependencia> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public void delete(Dependencia dependencia) {
            gravadas.remove(dependencia);
        }
    }
}
