package br.com.concordia.apps.concordia.services.obra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.exceptions.ConflitoException;
import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.LinhaImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.ImportacaoObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ImportacaoObraOutput;
import jakarta.persistence.EntityNotFoundException;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ObraServiceImportacaoEapCsvTest {
    private static final UUID ID_OBRA = UUID.randomUUID();

    private ProjetoObra obra;
    private ObraService service;
    /** linhas que o parser falso devolve: o ObraService lê o CSV pela porta IObraCsvParser */
    private ImportacaoObraInput lido;

    @BeforeEach
    void setUp() {
        obra = new ProjetoObra("Obra teste", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        service = new ObraService(
                new ObraRepositoryFake(),
                null,
                null,
                null,
                null,
                null,
                new ImportadorCronogramaDirector(),
                null,
                conteudo -> lido);
    }

    private ImportacaoObraOutput importar(UUID idObra, ImportacaoObraInput input) {
        lido = input;
        return service.importarEapCsv(
                idObra, new ArquivoImportacao("eap.csv", 1, new ByteArrayInputStream(new byte[] {1})));
    }

    private static LinhaImportacao agrupamento(int linha, String item, String descricao) {
        return new LinhaImportacao(linha, item, null, descricao, null, null);
    }

    @Test
    void montaArvoreDaEapPelaNumeracao() {
        var input = new ImportacaoObraInput(List.of(
                agrupamento(2, "1", "SERVIÇOS PRELIMINARES"),
                agrupamento(3, "1.1", "CANTEIRO"),
                new LinhaImportacao(4, "1.1.1", "103689", "PLACA", "M2", new BigDecimal("4.5")),
                agrupamento(5, "2", "INSTALAÇÕES")));

        var output = importar(ID_OBRA, input);

        assertThat(output.itensEapCriados()).isEqualTo(4);
        assertThat(obra.getCronogramas())
                .extracting(Cronograma::getNome)
                .containsExactly("SERVIÇOS PRELIMINARES", "CANTEIRO", "PLACA", "INSTALAÇÕES");

        var raiz = (Agrupamento) obra.getCronogramas().get(0);
        var canteiro = (Agrupamento) obra.getCronogramas().get(1);
        var placa = (AtividadeObra) obra.getCronogramas().get(2);
        assertThat(raiz.getPai()).isNull();
        assertThat(canteiro.getPai()).isSameAs(raiz);
        assertThat(placa.getPai()).isSameAs(canteiro);
        assertThat(raiz.getFilhos()).containsExactly(canteiro);
        assertThat(obra.getCronogramas().get(3).getPai()).isNull();
        assertThat(obra.getCronogramas()).extracting(Cronograma::getPosicao).isSorted();
    }

    @Test
    void rejeitaItemSemPaiAnterior() {
        var input = new ImportacaoObraInput(List.of(agrupamento(2, "1.1", "CANTEIRO")));

        assertThatThrownBy(() -> importar(ID_OBRA, input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Linha 2: item pai 1 do item 1.1 não foi encontrado antes dele.");
    }

    @Test
    void rejeitaItemDuplicado() {
        var input = new ImportacaoObraInput(List.of(agrupamento(2, "1", "A"), agrupamento(3, "1", "B")));

        assertThatThrownBy(() -> importar(ID_OBRA, input)).hasMessage("Linha 3: item 1 está duplicado.");
    }

    @Test
    void rejeitaObraQueJaPossuiEap() {
        obra.adicionarCronograma(new AgrupamentoObra(obra, "EXISTENTE", "1", null, null), null);
        var input = new ImportacaoObraInput(List.of(agrupamento(2, "1", "A")));

        assertThatThrownBy(() -> importar(ID_OBRA, input)).isInstanceOf(ConflitoException.class);
    }

    @Test
    void rejeitaObraInexistente() {
        var input = new ImportacaoObraInput(List.of());

        assertThatThrownBy(() -> importar(UUID.randomUUID(), input)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void rejeitaArquivoCsvVazio() {
        assertThatThrownBy(() -> service.importarEapCsv(ID_OBRA, new ArquivoImportacao("eap.csv", 0, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("O arquivo CSV não foi enviado ou está vazio.");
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
}
