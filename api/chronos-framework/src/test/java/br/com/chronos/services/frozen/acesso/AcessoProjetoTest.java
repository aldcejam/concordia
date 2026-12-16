package br.com.chronos.services.frozen.acesso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.port.IRepositorioProjeto;
import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** O acesso tipado é o que deixa os templates do núcleo sem conversões sem checagem. */
class AcessoProjetoTest {

    private Projeto projeto;
    private AtividadeDaAplicacao daAplicacao;
    private AtividadeEstranha estranha;
    private AcessoProjeto<Projeto, AtividadeDaAplicacao> acesso;

    @BeforeEach
    void setUp() {
        projeto = new Projeto("Projeto") {};
        ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
        daAplicacao = new AtividadeDaAplicacao(projeto);
        estranha = new AtividadeEstranha(projeto);
        acesso = new AcessoProjeto<>(new RepositorioDeUmProjeto(projeto), AtividadeDaAplicacao.class);
    }

    @Test
    void resolveOTipoDeAtividadeFixadoPelaSubclasseDoTemplate() {
        Class<AtividadeDaAplicacao> tipo =
                AcessoProjeto.tipoAtividadeDeclarado(InstanciaDoTemplate.class, TemplateDeTeste.class, 1);

        assertThat(tipo).isEqualTo(AtividadeDaAplicacao.class);
    }

    @Test
    void recusaClasseQueNaoEstendeOTemplate() {
        assertThatThrownBy(() -> AcessoProjeto.tipoAtividadeDeclarado(String.class, TemplateDeTeste.class, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TemplateDeTeste");
    }

    @Test
    void devolveAAtividadeNoTipoDaAplicacao() {
        projeto.adicionarCronograma(daAplicacao, null);

        Optional<AtividadeDaAplicacao> encontrada = acesso.buscarAtividade(projeto, daAplicacao.getId());

        assertThat(encontrada).containsSame(daAplicacao);
        assertThat(acesso.atividades(projeto)).containsExactly(daAplicacao);
        assertThat(acesso.buscarAtividade(projeto, UUID.randomUUID())).isEmpty();
    }

    @Test
    void falhaCedoQuandoOProjetoTemAtividadeDeOutroTipo() {
        projeto.adicionarCronograma(daAplicacao, null);
        projeto.adicionarCronograma(estranha, null);

        assertThatThrownBy(() -> acesso.atividades(projeto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(AtividadeEstranha.class.getName())
                .hasMessageContaining("AtividadeDaAplicacao");
        assertThatThrownBy(() -> acesso.buscarAtividade(projeto, estranha.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void carregaPelaPortaEAvisaQuandoOProjetoNaoExiste() {
        assertThat(acesso.carregar(projeto.getId())).isSameAs(projeto);

        UUID outro = UUID.randomUUID();
        assertThatThrownBy(() -> acesso.carregar(outro))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(outro.toString());
    }

    private abstract static class TemplateDeTeste<TipoProjeto extends Projeto, TipoAtividade extends Atividade> {}

    private static final class InstanciaDoTemplate extends TemplateDeTeste<Projeto, AtividadeDaAplicacao> {}

    private static final class AtividadeDaAplicacao extends Atividade {
        private AtividadeDaAplicacao(Projeto projeto) {
            super(projeto, "Da aplicação", "Da aplicação", null, 1000.0, null, null);
            ReflectionTestUtils.setField(this, "id", UUID.randomUUID());
        }
    }

    private static final class AtividadeEstranha extends Atividade {
        private AtividadeEstranha(Projeto projeto) {
            super(projeto, "Estranha", "Estranha", null, 2000.0, null, null);
            ReflectionTestUtils.setField(this, "id", UUID.randomUUID());
        }
    }

    private record RepositorioDeUmProjeto(Projeto projeto) implements IRepositorioProjeto<Projeto> {
        @Override
        public Optional<Projeto> findById(UUID id) {
            return projeto.getId().equals(id) ? Optional.of(projeto) : Optional.empty();
        }

        @Override
        public Projeto save(Projeto salvo) {
            return salvo;
        }
    }
}
