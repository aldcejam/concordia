package br.com.chronos.services.frozen.criacao;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import jakarta.annotation.Nullable;
import jakarta.persistence.EntityNotFoundException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.UUID;

/** Frozen: organiza a hierarquia do cronograma e delega a instanciação para a IFabricaCronograma. */
public class GerenciadorCronograma<P extends Projeto, A extends Atividade, DP, DA> {

    private final IFabricaCronograma<P, A, DP, DA> fabrica;
    private final IRepositorioProjeto<P> repositorio;
    private final IDependenciaRepository dependenciaRepository;

    public GerenciadorCronograma(IFabricaCronograma<P, A, DP, DA> fabrica, IRepositorioProjeto<P> repositorio) {
        this(fabrica, repositorio, null);
    }

    public GerenciadorCronograma(
            IFabricaCronograma<P, A, DP, DA> fabrica,
            IRepositorioProjeto<P> repositorio,
            @Nullable IDependenciaRepository dependenciaRepository) {
        this.fabrica = fabrica;
        this.repositorio = repositorio;
        this.dependenciaRepository = dependenciaRepository;
    }

    public P criarProjeto(DP dados) {
        P projeto = fabrica.criarProjeto(dados);
        return repositorio.save(projeto);
    }

    public A adicionarAtividade(UUID projetoId, DA dados, @Nullable UUID paiId) {
        P projeto = carregar(projetoId);
        Agrupamento pai = localizarGrupoPai(projeto, paiId);
        A atividade = fabrica.criarAtividade(projeto, dados);
        return anexar(projeto, atividade, pai);
    }

    public Agrupamento criarGrupo(
            UUID projetoId, String nome, @Nullable String codigo, @Nullable UUID paiId, @Nullable Double posicao) {
        P projeto = carregar(projetoId);
        Agrupamento pai = localizarGrupoPai(projeto, paiId);
        Agrupamento grupo = fabrica.criarGrupo(projeto, nome, codigo, pai, posicao);
        return anexar(projeto, grupo, pai);
    }

    public void moverCronograma(Cronograma cronograma, @Nullable Cronograma referencia, Double novaPosicao) {
        cronograma.moverParaLogoApos(referencia, novaPosicao);
    }

    public void removerCronograma(P projeto, Cronograma cronograma) {
        if (cronograma.getPai() != null) {
            cronograma.getPai().remover(cronograma);
        }
        projeto.getCronogramas().remove(cronograma);
    }

    public Dependencia cadastrarDependencia(
            P projeto,
            Atividade predecessora,
            Atividade sucessora,
            TipoDependencia tipo,
            int desfasamentoDias,
            boolean obrigatoria) {
        Dependencia dependencia =
                new Dependencia(projeto, predecessora, sucessora, tipo, desfasamentoDias, obrigatoria);
        return dependenciaRepository != null ? dependenciaRepository.save(dependencia) : dependencia;
    }

    private P carregar(UUID projetoId) {
        return repositorio
                .findById(projetoId)
                .orElseThrow(
                        () -> new EntityNotFoundException("Projeto com ID %s não foi encontrado".formatted(projetoId)));
    }

    private @Nullable Agrupamento localizarGrupoPai(P projeto, @Nullable UUID paiId) {
        if (paiId == null) {
            return null;
        }
        Cronograma cronograma = projeto.getCronogramas().stream()
                .filter(c -> c.getId().equals(paiId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Cronograma com ID %s não foi encontrado no projeto".formatted(paiId)));
        if (cronograma instanceof Agrupamento grupo) {
            return grupo;
        }
        throw new IllegalArgumentException("O cronograma pai com ID %s não é um agrupamento.".formatted(paiId));
    }

    /**
     * Encaixa o cronograma na árvore, salva o projeto e devolve a instância que o JPA passou a gerenciar. Quando o
     * projeto já existe, o save faz merge e o cronograma novo vira uma cópia gerenciada (com id); devolver o objeto
     * original deixaria o chamador com id nulo e com alterações que nunca seriam gravadas.
     */
    @SuppressWarnings("unchecked")
    private <C extends Cronograma> C anexar(P projeto, C cronograma, @Nullable Agrupamento pai) {
        Set<Cronograma> antes = Collections.newSetFromMap(new IdentityHashMap<>());
        antes.addAll(projeto.getCronogramas());
        projeto.adicionarCronograma(cronograma, pai);
        P salvo = repositorio.save(projeto);
        return salvo.getCronogramas().stream()
                .filter(c -> !antes.contains(c) && c.getClass() == cronograma.getClass())
                .map(c -> (C) c)
                .findFirst()
                .orElse(cronograma);
    }
}
