package br.com.chronos.services.hot.medicao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** O template de medição testado sozinho, com hot spots falsos: o fluxo é do núcleo, as decisões são da aplicação. */
class GerenciadorMedicoesTest {

    private Projeto projeto;
    private AtividadeTeste predecessora;
    private AtividadeTeste sucessora;
    private IDependenciaRepository dependenciaRepository;
    private final AtomicBoolean salvou = new AtomicBoolean(false);
    private final AtomicInteger chamadasDaRegra = new AtomicInteger();
    private MedicoesDeTeste gerenciador;

    @BeforeEach
    void setUp() {
        projeto = new Projeto("Projeto") {};
        ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
        predecessora = new AtividadeTeste(projeto, "P1", 1000.0);
        sucessora = new AtividadeTeste(projeto, "S1", 2000.0);
        projeto.adicionarCronograma(predecessora, null);
        projeto.adicionarCronograma(sucessora, null);

        dependenciaRepository = mock(IDependenciaRepository.class);
        when(dependenciaRepository.findByProjetoId(projeto.getId()))
                .thenReturn(List.of(new Dependencia(projeto, predecessora, sucessora, TipoDependencia.FI, 0, true)));
        gerenciador = new MedicoesDeTeste(
                new RegraContada(chamadasDaRegra),
                new GerenciadorDependencias(dependenciaRepository),
                new RepositorioDeUmProjeto(projeto, salvou));
    }

    @Test
    void bloqueiaOInicioComPredecessoraPendenteUsandoAMensagemDaAplicacao() {
        MedicaoInput inicio = new MedicaoInput(new BigDecimal("30"), BigDecimal.ZERO, null, null, null);

        assertThatThrownBy(() -> gerenciador.registrarMedicao(projeto.getId(), sucessora.getId(), inicio))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("S1 espera P1");
        assertThat(sucessora.getMedicoes()).isEmpty();
        assertThat(salvou).isFalse();
    }

    @Test
    void medicaoSemExecucaoNaoConsultaAsPrecedencias() {
        MedicaoInput nota = new MedicaoInput(BigDecimal.ZERO, BigDecimal.ZERO, "Só uma nota", null, null);

        ComprovanteMedicao comprovante = gerenciador.registrarMedicao(projeto.getId(), sucessora.getId(), nota);

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("0");
        assertThat(sucessora.getMedicoes()).hasSize(1);
        assertThat(salvou).isTrue();
        verify(dependenciaRepository, never()).findByProjetoId(any());
    }

    @Test
    void liberaOInicioQuandoAPredecessoraTerminou() {
        predecessora.registrarMedicao(new BigDecimal("100"), BigDecimal.ONE, null, null, null);
        MedicaoInput inicio = new MedicaoInput(new BigDecimal("30"), BigDecimal.ZERO, null, null, null);

        ComprovanteMedicao comprovante = gerenciador.registrarMedicao(projeto.getId(), sucessora.getId(), inicio);

        assertThat(comprovante.percentualExecutado()).isEqualByComparingTo("30");
        assertThat(comprovante.atrasada()).isFalse();
        assertThat(salvou).isTrue();
    }

    @Test
    void recusaAtividadeDeOutroTipoAntesDeChamarARegra() {
        Atividade estranha = new Atividade(projeto, "Estranha", "Estranha", null, 3000.0, null, null) {};
        ReflectionTestUtils.setField(estranha, "id", UUID.randomUUID());
        projeto.adicionarCronograma(estranha, null);
        MedicaoInput medicao = new MedicaoInput(BigDecimal.TEN, BigDecimal.ZERO, null, null, null);

        assertThatThrownBy(() -> gerenciador.registrarMedicao(projeto.getId(), estranha.getId(), medicao))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AtividadeTeste");
        assertThat(chamadasDaRegra).hasValue(0);
    }

    @Test
    void avisaQuandoAAtividadeNaoEstaNoProjeto() {
        MedicaoInput medicao = new MedicaoInput(BigDecimal.TEN, BigDecimal.ZERO, null, null, null);

        assertThatThrownBy(() -> gerenciador.registrarMedicao(projeto.getId(), UUID.randomUUID(), medicao))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private static final class AtividadeTeste extends Atividade {
        private AtividadeTeste(Projeto projeto, String codigo, Double posicao) {
            super(projeto, codigo, codigo, null, posicao, null, null);
            ReflectionTestUtils.setField(this, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(this, "codigo", codigo);
        }
    }

    private static final class MedicoesDeTeste extends GerenciadorMedicoes<Projeto, AtividadeTeste> {
        private MedicoesDeTeste(
                IRegraCalculoProgresso<AtividadeTeste> regra,
                GerenciadorDependencias dependencias,
                IRepositorioProjeto<Projeto> repositorio) {
            super(regra, dependencias, repositorio);
        }

        @Override
        protected String mensagemBloqueio(AtividadeTeste atividade, List<String> pendentes) {
            return "%s espera %s".formatted(atividade.getCodigo(), String.join(", ", pendentes));
        }

        @Override
        protected boolean detectarAtraso(AtividadeTeste atividade, OffsetDateTime referencia) {
            return false;
        }
    }

    private record RegraContada(AtomicInteger chamadas) implements IRegraCalculoProgresso<AtividadeTeste> {
        @Override
        public void validarMedicao(AtividadeTeste atividade, MedicaoInput medicao) {
            chamadas.incrementAndGet();
        }

        @Override
        public BigDecimal calcularPercentual(AtividadeTeste atividade, MedicaoInput medicao) {
            return medicao.percentualExecutado();
        }

        @Override
        public BigDecimal calcularPeso(AtividadeTeste atividade, Projeto projeto) {
            return BigDecimal.ONE;
        }
    }

    private record RepositorioDeUmProjeto(Projeto projeto, AtomicBoolean salvou)
            implements IRepositorioProjeto<Projeto> {
        @Override
        public Optional<Projeto> findById(UUID id) {
            return projeto.getId().equals(id) ? Optional.of(projeto) : Optional.empty();
        }

        @Override
        public Projeto save(Projeto salvo) {
            salvou.set(true);
            return salvo;
        }
    }
}
