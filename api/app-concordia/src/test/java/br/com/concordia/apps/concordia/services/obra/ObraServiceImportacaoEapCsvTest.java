package br.com.concordia.apps.concordia.services.obra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.infra.exceptions.PlanilhaInvalidaException;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.criacao.FabricaCronogramaObra;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorEapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.EapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ErroImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.LinhaImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.NoEapResumo;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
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

/** Importação pela rota única com um arquivo .csv: o ObraService escolhe o parser CSV e o ImportadorEapCsv. */
class ObraServiceImportacaoEapCsvTest {
    private static final DadosObraImportacao DADOS =
            new DadosObraImportacao("Obra do CSV", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);

    private final List<ProjetoObra> salvas = new ArrayList<>();
    /** linhas que o parser falso devolve: o LeitorArquivoImportacao o escolhe pela extensão .csv */
    private List<LinhaImportacao> lidas = List.of();

    private final ObraRepositoryFake obras = new ObraRepositoryFake();
    private final GerenciadorCronograma<ProjetoObra, AgrupamentoObra, AtividadeObra, ObraInput, EtapaInput> cronograma =
            new GerenciadorCronograma<>(
                    new FabricaCronogramaObra(mock(IEmpresaRepository.class)),
                    obras,
                    mock(IDependenciaRepository.class));

    private final ObraService service = new ObraService(
            new CronogramaObraService(null, null, null, cronograma),
            cronograma,
            null,
            null,
            new LeitorArquivoImportacao(List.of(new ParserFake(List.of(".csv"), conteudo -> new EapCsv(lidas)))));

    private static ArquivoImportacao csv() {
        return new ArquivoImportacao("eap.csv", 1, new ByteArrayInputStream(new byte[] {1}));
    }

    private static LinhaImportacao agrupamento(int linha, String item, String descricao) {
        return new LinhaImportacao(linha, item, null, descricao, null, null);
    }

    private static List<LinhaImportacao> exemplo() {
        return List.of(
                agrupamento(2, "1", "SERVIÇOS PRELIMINARES"),
                agrupamento(3, "1.1", "CANTEIRO"),
                new LinhaImportacao(4, "1.1.1", "103689", "PLACA", "M2", new BigDecimal("4.5")),
                agrupamento(5, "2", "INSTALAÇÕES"));
    }

    @Test
    void criaObraComAEapPelaNumeracao() {
        lidas = exemplo();

        ResultadoImportacao resultado = service.importar(csv(), DADOS);

        ProjetoObra obra = salvas.getFirst();
        assertThat(resultado.descricaoObra()).isEqualTo("Obra do CSV");
        assertThat(resultado.resumo().formato()).isEqualTo(ImportadorEapCsv.FORMATO);
        assertThat(obra.getCronogramas())
                .extracting(Cronograma::getNome)
                .containsExactly("SERVIÇOS PRELIMINARES", "CANTEIRO", "PLACA", "INSTALAÇÕES");

        Agrupamento raiz = (Agrupamento) obra.getCronogramas().get(0);
        Agrupamento canteiro = (Agrupamento) obra.getCronogramas().get(1);
        AtividadeObra placa = (AtividadeObra) obra.getCronogramas().get(2);
        assertThat(raiz.getPai()).isNull();
        assertThat(canteiro.getPai()).isSameAs(raiz);
        assertThat(placa.getPai()).isSameAs(canteiro);
        assertThat(placa.getCodigoComposicao()).isEqualTo("103689");
        assertThat(placa.getMacroetapa()).isEqualTo("SERVIÇOS PRELIMINARES › CANTEIRO");
        assertThat(obra.getCronogramas().get(3).getPai()).isNull();
        assertThat(obra.getCronogramas()).extracting(Cronograma::getPosicao).isSorted();
    }

    @Test
    void preVisualizaSemPersistir() {
        lidas = exemplo();

        ResumoImportacao resumo = service.resumir(csv());

        assertThat(resumo.valida()).isTrue();
        assertThat(resumo.totalItens()).isEqualTo(1);
        assertThat(resumo.totalMacroetapas()).isEqualTo(2);
        assertThat(resumo.totalSubetapas()).isEqualTo(1);
        assertThat(resumo.eap()).extracting(NoEapResumo::codigoEap).containsExactly("1", "2");
        assertThat(resumo.eap().get(0).filhos().get(0).filhos())
                .extracting(NoEapResumo::codigoEap)
                .containsExactly("1.1.1");
        assertThat(salvas).isEmpty();
    }

    @Test
    void relataItemSemPaiAnteriorEDuplicadoSemPersistir() {
        lidas = List.of(agrupamento(2, "1.1", "CANTEIRO"), agrupamento(3, "2", "A"), agrupamento(4, "2", "B"));

        assertThat(service.resumir(csv()).erros())
                .extracting(ErroImportacao::mensagem)
                .containsExactly("Item pai 1 do item 1.1 não foi encontrado antes dele.", "Item 2 está duplicado.");
        assertThatThrownBy(() -> service.importar(csv(), DADOS)).isInstanceOf(PlanilhaInvalidaException.class);
        assertThat(salvas).isEmpty();
    }

    @Test
    void exigeDescricaoPorqueOCsvNaoTemNomeDaObra() {
        lidas = exemplo();
        DadosObraImportacao semDescricao =
                new DadosObraImportacao(null, UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);

        assertThatThrownBy(() -> service.importar(csv(), semDescricao))
                .isInstanceOfSatisfying(
                        PlanilhaInvalidaException.class,
                        ex -> assertThat(ex.getErros())
                                .extracting(ErroImportacao::mensagem)
                                .anyMatch(msg -> msg.startsWith("Informe a descrição da obra")));
    }

    private class ObraRepositoryFake implements IObraRepository {
        @Override
        public ProjetoObra save(ProjetoObra o) {
            salvas.add(o);
            return o;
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
}
