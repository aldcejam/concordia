package br.com.concordia.apps.concordia.services.obra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.infra.exceptions.PlanilhaInvalidaException;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.criacao.FabricaCronogramaObra;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorPlanilhaSinapi;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ErroImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ItemPlanilha;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.NoEapResumo;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.PlanilhaOrcamento;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.SecaoPlanilha;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ResultadoImportacao;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ObraServiceImportacaoPlanilhaTest {
    private static final DadosObraImportacao DADOS =
            new DadosObraImportacao(null, UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);

    private final List<ProjetoObra> salvas = new ArrayList<>();
    /** planilha que o parser falso devolve: o LeitorArquivoImportacao o escolhe pela extensão */
    private PlanilhaOrcamento lida;

    private final ObraRepositoryFake obras = new ObraRepositoryFake();
    private final GerenciadorCronograma<ProjetoObra, AgrupamentoObra, AtividadeObra, ObraInput, EtapaInput> cronograma =
            new GerenciadorCronograma<>(
                    new FabricaCronogramaObra(new EmpresaRepositoryFake()), obras, mock(IDependenciaRepository.class));

    private final ObraService service = new ObraService(
            new CronogramaObraService(new EmpresaRepositoryFake(), null, null, cronograma),
            cronograma,
            null,
            null,
            new LeitorArquivoImportacao(List.of(new ParserFake(List.of(".xlsx", ".xls"), conteudo -> lida))));

    private static ArquivoImportacao arquivo(String nome) {
        return new ArquivoImportacao(nome, 1, new ByteArrayInputStream(new byte[] {1}));
    }

    private ResumoImportacao resumir(PlanilhaOrcamento planilha) {
        lida = planilha;
        return service.resumir(arquivo("orcamento.xlsx"));
    }

    private ResultadoImportacao importar(PlanilhaOrcamento planilha, DadosObraImportacao dados) {
        lida = planilha;
        return service.importar(arquivo("orcamento.xlsx"), dados);
    }

    private static ItemPlanilha item(int linha, String codigo, String banco, String codigoComposicao, String total) {
        return new ItemPlanilha(
                linha,
                codigo,
                codigoComposicao,
                banco,
                "SERVIÇO " + codigo,
                null,
                "m²",
                BigDecimal.TEN,
                null,
                new BigDecimal(total).divide(BigDecimal.TEN),
                new BigDecimal(total));
    }

    private static PlanilhaOrcamento planilha(List<SecaoPlanilha> secoes, List<ItemPlanilha> itens) {
        return new PlanilhaOrcamento("Teste", "OBRA DA PLANILHA", new BigDecimal("25"), secoes, itens, List.of());
    }

    private static PlanilhaOrcamento exemplo() {
        return planilha(
                List.of(
                        new SecaoPlanilha(1, "1", "SERVIÇOS PRELIMINARES", new BigDecimal("300")),
                        new SecaoPlanilha(2, "1.1", "CANTEIRO", null),
                        new SecaoPlanilha(5, "2", "PAVIMENTAÇÃO", null)),
                List.of(
                        item(3, "1.1.1", "SINAPI", "103689", "100"),
                        item(4, "1.1.2", "Próprio", "SERV01", "200"),
                        item(6, "2.1", null, null, "700")));
    }

    @Test
    void resumeArvoreCustosEPesos() {
        ResumoImportacao resumo = resumir(exemplo());

        assertThat(resumo.valida()).isTrue();
        assertThat(resumo.totalItens()).isEqualTo(3);
        assertThat(resumo.totalMacroetapas()).isEqualTo(2);
        assertThat(resumo.totalSubetapas()).isEqualTo(1);
        assertThat(resumo.valorTotalComBdi()).isEqualByComparingTo("1000");
        assertThat(resumo.valorTotalSemBdi()).isEqualByComparingTo("800");
        assertThat(resumo.somaPesos()).isEqualByComparingTo("100");

        NoEapResumo preliminares = resumo.eap().get(0);
        assertThat(preliminares.pesoPercentual()).isEqualByComparingTo("30");
        assertThat(preliminares.quantidadeItens()).isEqualTo(2);
        assertThat(preliminares.filhos().get(0).codigoEap()).isEqualTo("1.1");
        assertThat(preliminares.filhos().get(0).filhos())
                .extracting(NoEapResumo::codigoEap)
                .containsExactly("1.1.1", "1.1.2");
        assertThat(resumo.eap().get(1).pesoPercentual()).isEqualByComparingTo("70");
    }

    @Test
    void cadastraItensSemBancoComoComposicaoPropria() {
        ResumoImportacao resumo = resumir(exemplo());

        assertThat(resumo.composicoesProprias()).isEqualTo(2);
        NoEapResumo pavimentacao = resumo.eap().get(1).filhos().get(0);
        assertThat(pavimentacao.banco()).isEqualTo(ImportadorPlanilhaSinapi.COMPOSICAO_PROPRIA);
        assertThat(resumo.avisos()).anyMatch(aviso -> aviso.contains("composição própria"));
    }

    @Test
    void avisaQuandoTotalInformadoDivergeDaSomaDosItens() {
        PlanilhaOrcamento dados = planilha(
                List.of(new SecaoPlanilha(1, "1", "SERVIÇOS", new BigDecimal("999"))),
                List.of(item(2, "1.1", "SINAPI", "1", "100")));

        assertThat(resumir(dados).avisos()).anyMatch(aviso -> aviso.startsWith("Seção 1: total informado"));
    }

    @Test
    void relataCodigosDuplicados() {
        PlanilhaOrcamento dados = planilha(
                List.of(new SecaoPlanilha(1, "1", "SERVIÇOS", null)),
                List.of(item(2, "1.1", "SINAPI", "1", "100"), item(3, "1.1", "SINAPI", "2", "100")));

        ResumoImportacao resumo = resumir(dados);

        assertThat(resumo.valida()).isFalse();
        assertThat(resumo.erros()).containsExactly(ErroImportacao.naLinha(3, "A", "Código EAP 1.1 está duplicado."));
    }

    @Test
    void persisteObraComMacroetapasSubetapasEItens() {
        ResultadoImportacao resultado = importar(exemplo(), DADOS);

        ProjetoObra obra = salvas.getFirst();
        assertThat(resultado.descricaoObra()).isEqualTo("OBRA DA PLANILHA");
        assertThat(obra.getItensSinapi()).hasSize(3);
        assertThat(obra.getCronogramas())
                .extracting(Cronograma::getCodigo)
                .containsExactly("1", "1.1", "1.1.1", "1.1.2", "2", "2.1");
        assertThat(obra.getCronogramas()).extracting(Cronograma::getPosicao).isSorted();

        AtividadeObra placa = (AtividadeObra) obra.getCronogramas().get(2);
        assertThat(placa.getPai().getCodigo()).isEqualTo("1.1");
        assertThat(placa.getMacroetapa()).isEqualTo("SERVIÇOS PRELIMINARES › CANTEIRO");
        assertThat(placa.getPercentualBdi()).isEqualByComparingTo("25");
        assertThat(obra.getCronogramas().get(0)).isInstanceOf(Agrupamento.class);
    }

    @Test
    void usaDescricaoInformadaPeloUsuario() {
        DadosObraImportacao dados =
                new DadosObraImportacao("  Minha obra  ", UnidadeFederativa.PB, ZoneId.of("America/Fortaleza"), null);

        assertThat(importar(exemplo(), dados).descricaoObra()).isEqualTo("Minha obra");
    }

    @Test
    void naoPersistePlanilhaComErros() {
        PlanilhaOrcamento comErro = new PlanilhaOrcamento(
                "Teste",
                "OBRA",
                null,
                List.of(),
                List.of(),
                List.of(ErroImportacao.naLinha(17, "H", "Item 1.1.1: quantidade \"]\" não é um número válido.")));

        assertThatThrownBy(() -> importar(comErro, DADOS))
                .isInstanceOfSatisfying(
                        PlanilhaInvalidaException.class,
                        ex -> assertThat(ex.getErros())
                                .extracting(ErroImportacao::linha)
                                .containsExactly(17));
        assertThat(salvas).isEmpty();
    }

    @Test
    void exigeDescricaoQuandoPlanilhaNaoTemNomeDaObra() {
        PlanilhaOrcamento semNome = new PlanilhaOrcamento(
                "Teste", null, null, List.of(), List.of(item(1, "1", "SINAPI", "1", "10")), List.of());

        assertThatThrownBy(() -> importar(semNome, DADOS))
                .isInstanceOf(PlanilhaInvalidaException.class)
                .satisfies(ex -> assertThat(((PlanilhaInvalidaException) ex).getErros())
                        .extracting(ErroImportacao::mensagem)
                        .anyMatch(msg -> msg.startsWith("Informe a descrição da obra")));
    }

    private class ObraRepositoryFake implements IObraRepository {
        @Override
        public ProjetoObra save(ProjetoObra obra) {
            salvas.add(obra);
            return obra;
        }

        @Override
        public Optional<ProjetoObra> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public List<ProjetoObra> findAll() {
            return salvas;
        }

        @Override
        public boolean existsById(UUID id) {
            return false;
        }

        @Override
        public void deleteById(UUID id) {}
    }

    private static class EmpresaRepositoryFake implements IEmpresaRepository {
        @Override
        public Empresa save(Empresa empresa) {
            return empresa;
        }

        @Override
        public Optional<Empresa> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public List<Empresa> findAll() {
            return List.of();
        }

        @Override
        public boolean existsById(UUID id) {
            return false;
        }

        @Override
        public void deleteById(UUID id) {}
    }
}
