package br.com.concordia.apps.devflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.services.hot.importacao.BacklogJsonBuilder;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.EpicoImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.ItemImportado;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class BacklogJsonBuilderTest {

    private static ItemImportado item(String chave, int pontos, List<String> dependeDe) {
        return new ItemImportado(
                chave,
                "Título " + chave,
                null,
                null,
                pontos,
                20,
                "squad",
                null,
                BigDecimal.TEN,
                List.of("ok"),
                dependeDe);
    }

    private static BacklogImportado backlog(List<ItemImportado> itens) {
        return new BacklogImportado(
                "Checkout v2", 21, null, List.of(new EpicoImportado("EP-1", "Pagamentos", null, itens)));
    }

    @Test
    void directorMontaProjetoEpicosItensEDependencias() {
        BacklogJsonBuilder builder = new BacklogJsonBuilder(backlog(List.of(
                item("DB-1", 3, List.of()), item("API-1", 5, List.of("DB-1")), item("UI-1", 8, List.of("API-1")))));

        ProjetoDevFlow projeto = (ProjetoDevFlow) new ImportadorCronogramaDirector().construirCronograma(builder);

        assertThat(projeto.getVelocityPontos()).isEqualTo(21);
        assertThat(projeto.getCronogramas())
                .filteredOn(AgrupamentoDevFlow.class::isInstance)
                .hasSize(1);
        assertThat(projeto.getItensBacklog())
                .extracting(AtividadeDevFlow::getCodigo)
                .containsExactly("DB-1", "API-1", "UI-1");
        assertThat(projeto.getItensBacklog()).allMatch(i -> i.getPai() instanceof AgrupamentoDevFlow);
        assertThat(builder.getDependencias())
                .extracting(d ->
                        d.getPredecessora().getCodigo() + "→" + d.getSucessora().getCodigo())
                .containsExactly("DB-1→API-1", "API-1→UI-1");
    }

    @Test
    void recusaDependenciaDeChaveInexistente() {
        BacklogJsonBuilder builder = new BacklogJsonBuilder(backlog(List.of(item("API-1", 5, List.of("DB-9")))));
        assertThatThrownBy(() -> new ImportadorCronogramaDirector().construirCronograma(builder))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DB-9");
    }

    @Test
    void recusaCicloNoBacklog() {
        BacklogJsonBuilder builder =
                new BacklogJsonBuilder(backlog(List.of(item("A", 1, List.of("B")), item("B", 1, List.of("A")))));
        assertThatThrownBy(() -> new ImportadorCronogramaDirector().construirCronograma(builder))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ciclo");
    }
}
