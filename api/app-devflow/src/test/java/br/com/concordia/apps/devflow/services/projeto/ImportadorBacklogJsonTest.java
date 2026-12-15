package br.com.concordia.apps.devflow.services.projeto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.services.hot.criacao.FabricaCronogramaDevFlow;
import br.com.concordia.apps.devflow.services.hot.importacao.ImportadorBacklogJson;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.EpicoImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.ItemImportado;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryInput;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ImportadorBacklogJsonTest {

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
    void importarMontaProjetoEpicosItensEDependencias() {
        ImportadorBacklogJson importador = new ImportadorBacklogJson(backlog(List.of(
                item("DB-1", 3, List.of()), item("API-1", 5, List.of("DB-1")), item("UI-1", 8, List.of("API-1")))));

        ProjetoDevFlow projeto = importador.importar();

        assertThat(projeto.getVelocityPontos()).isEqualTo(21);
        assertThat(projeto.getCronogramas())
                .filteredOn(AgrupamentoDevFlow.class::isInstance)
                .hasSize(1);
        assertThat(projeto.getItensBacklog())
                .extracting(AtividadeDevFlow::getCodigo)
                .containsExactly("DB-1", "API-1", "UI-1");
        assertThat(projeto.getItensBacklog()).allMatch(i -> i.getPai() instanceof AgrupamentoDevFlow);
        assertThat(importador.getVinculos())
                .extracting(
                        v -> v.predecessora().getCodigo() + "→" + v.sucessora().getCodigo())
                .containsExactly("DB-1→API-1", "API-1→UI-1");
    }

    @Test
    void recusaDependenciaDeChaveInexistente() {
        ImportadorBacklogJson importador =
                new ImportadorBacklogJson(backlog(List.of(item("API-1", 5, List.of("DB-9")))));
        assertThatThrownBy(() -> importador.importar())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DB-9");
    }

    @Test
    void cicloNoBacklogEhDeclaradoPeloImportadorERecusadoPeloNucleo() {
        ImportadorBacklogJson importador =
                new ImportadorBacklogJson(backlog(List.of(item("A", 1, List.of("B")), item("B", 1, List.of("A")))));
        List<Dependencia> gravadas = new ArrayList<>();
        GerenciadorCronograma<
                        ProjetoDevFlow, AgrupamentoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput>
                cronograma = new GerenciadorCronograma<>(
                        new FabricaCronogramaDevFlow(),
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

    /** Simula o JPA: o save do projeto atribui id ao projeto e a cada cronograma. */
    private static final class ProjetoRepositoryFake implements IRepositorioProjeto<ProjetoDevFlow> {
        @Override
        public Optional<ProjetoDevFlow> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public ProjetoDevFlow save(ProjetoDevFlow projeto) {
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
