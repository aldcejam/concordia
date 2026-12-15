package br.com.chronos.services.hot.reprogramacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** O template de reprogramação testado sozinho: candidatas e travas são do núcleo, parecer e veto da aplicação. */
class VerificadorAtrasosERecomendacaoTest {

    private Projeto projeto;
    private AtividadeTeste atrasada;
    private AtividadeTeste dependente;
    private final List<List<AtividadeTeste>> livresRecebidas = new ArrayList<>();
    private final AtomicBoolean salvou = new AtomicBoolean(false);
    private IDependenciaRepository dependenciaRepository;

    @BeforeEach
    void setUp() {
        projeto = new Projeto("Projeto") {};
        ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
        atrasada = adicionar("A1", 1000.0);
        dependente = adicionar("A2", 2000.0);
        dependenciaRepository = mock(IDependenciaRepository.class);
        when(dependenciaRepository.findByProjetoId(projeto.getId()))
                .thenReturn(List.of(new Dependencia(projeto, atrasada, dependente, TipoDependencia.FI, 0, true)));
    }

    @Test
    void semCandidataDevolveOParecerDoNucleoSemChamarARegra() {
        PlanoReprogramacao plano = verificador(false).analisarAtraso(projeto.getId(), "Chuva");

        assertThat(plano.atividadeAtrasadaCodigo()).isEqualTo("A1");
        assertThat(plano.motivo()).isEqualTo("Chuva");
        assertThat(plano.parecer()).contains("não possui outras atividades disponíveis");
        assertThat(plano.sugestoes()).isEmpty();
        assertThat(livresRecebidas).isEmpty();
    }

    @Test
    void entregaARegraSoAsCandidatasIndependentesNoTipoDaAplicacao() {
        AtividadeTeste livre = adicionar("A3", 3000.0);

        PlanoReprogramacao plano = verificador(false).analisarAtraso(projeto.getId(), "Chuva");

        assertThat(plano.parecer()).isEqualTo("parecer da aplicação");
        assertThat(livresRecebidas).containsExactly(List.of(livre));
    }

    @Test
    void projetoSemAtividadesNaoTemOQueAnalisar() {
        Projeto vazio = new Projeto("Vazio") {};
        ReflectionTestUtils.setField(vazio, "id", UUID.randomUUID());
        ReprogramacaoDeTeste verificador = new ReprogramacaoDeTeste(
                new RegraQueAnota(livresRecebidas),
                new GerenciadorDependencias(dependenciaRepository),
                new RepositorioDeUmProjeto(vazio, salvou),
                false);

        assertThatThrownBy(() -> verificador.analisarAtraso(vazio.getId(), "Chuva"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void vetoDaAplicacaoImpedeOAdiantamentoSemGravar() {
        AtividadeTeste livre = adicionar("A3", 3000.0);

        assertThatThrownBy(
                        () -> verificador(true).aplicarAdiantamento(projeto.getId(), atrasada.getId(), livre.getId()))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("veto da aplicação");
        assertThat(livre.getPosicao()).isEqualTo(3000.0);
        assertThat(salvou).isFalse();
    }

    @Test
    void semVetoMoveACandidataParaLogoAposAAtrasada() {
        AtividadeTeste livre = adicionar("A3", 3000.0);

        verificador(false).aplicarAdiantamento(projeto.getId(), atrasada.getId(), livre.getId());

        assertThat(livre.getPosicao()).isEqualTo(1500.0);
        assertThat(salvou).isTrue();
    }

    private ReprogramacaoDeTeste verificador(boolean vetar) {
        return new ReprogramacaoDeTeste(
                new RegraQueAnota(livresRecebidas),
                new GerenciadorDependencias(dependenciaRepository),
                new RepositorioDeUmProjeto(projeto, salvou),
                vetar);
    }

    private AtividadeTeste adicionar(String codigo, Double posicao) {
        AtividadeTeste atividade = new AtividadeTeste(projeto, codigo, posicao);
        projeto.adicionarCronograma(atividade, null);
        return atividade;
    }

    private static final class AtividadeTeste extends Atividade {
        private AtividadeTeste(Projeto projeto, String codigo, Double posicao) {
            super(projeto, codigo, codigo, null, posicao, null, null);
            ReflectionTestUtils.setField(this, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(this, "codigo", codigo);
        }
    }

    private static final class ReprogramacaoDeTeste
            extends VerificadorAtrasosERecomendacao<Projeto, AtividadeTeste, String> {
        private final boolean vetar;

        private ReprogramacaoDeTeste(
                IRegraRecomendacaoAdiantamento<AtividadeTeste> regra,
                GerenciadorDependencias dependencias,
                IRepositorioProjeto<Projeto> repositorio,
                boolean vetar) {
            super(regra, dependencias, repositorio);
            this.vetar = vetar;
        }

        @Override
        protected ContextoAtraso montarContexto(Projeto projeto, String motivo) {
            UUID primeira = projeto.listarAtividades().get(0).getId();
            return new ContextoAtraso(primeira, motivo, 3);
        }

        @Override
        protected void validarAdiantamento(AtividadeTeste atrasada, AtividadeTeste escolhida) {
            if (vetar) {
                throw new ConflitoException("veto da aplicação");
            }
        }
    }

    private record RegraQueAnota(List<List<AtividadeTeste>> recebidas)
            implements IRegraRecomendacaoAdiantamento<AtividadeTeste> {
        @Override
        public ResultadoRecomendacao recomendar(
                AtividadeTeste atrasada, List<AtividadeTeste> livres, ContextoAtraso ctx) {
            recebidas.add(livres);
            return new ResultadoRecomendacao("parecer da aplicação", List.of());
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
