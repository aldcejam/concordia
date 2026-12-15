package br.com.chronos.services.hot.reprogramacao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ResultadoRecomendacao;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

public abstract class VerificadorAtrasosERecomendacao<P extends Projeto, A extends Atividade, I> {

    private final IRegraRecomendacaoAdiantamento<A> regraRecomendacao;
    private final GerenciadorDependencias dependencias;
    private final IRepositorioProjeto<P> repositorio;
    private final TransactionOperations tx;

    protected VerificadorAtrasosERecomendacao(
            IRegraRecomendacaoAdiantamento<A> regraRecomendacao,
            GerenciadorDependencias dependencias,
            IRepositorioProjeto<P> repositorio) {
        this(regraRecomendacao, dependencias, repositorio, TransactionOperations.withoutTransaction());
    }

    protected VerificadorAtrasosERecomendacao(
            IRegraRecomendacaoAdiantamento<A> regraRecomendacao,
            GerenciadorDependencias dependencias,
            IRepositorioProjeto<P> repositorio,
            TransactionOperations tx) {
        this.regraRecomendacao = regraRecomendacao;
        this.dependencias = dependencias;
        this.repositorio = repositorio;
        this.tx = tx == null ? TransactionOperations.withoutTransaction() : tx;
    }

    public final PlanoReprogramacao analisarAtraso(UUID projetoId, I input) {
        return tx.execute(status -> {
            P projeto = carregarProjeto(projetoId);
            @SuppressWarnings("unchecked")
            List<A> atividades =
                    projeto.listarAtividades().stream().map(r -> (A) r).toList();
            if (atividades.isEmpty()) {
                throw new IllegalArgumentException("O projeto não possui atividades cadastradas para análise.");
            }

            ContextoAtraso ctx = montarContexto(projeto, input);
            A atrasada = identificarAtividadeAtrasada(atividades, ctx.atividadeAtrasadaId());
            List<A> livres = dependencias.buscarCandidatasIndependentes(atrasada);

            String codigoAtrasada = atrasada.getCodigo() != null ? atrasada.getCodigo() : "";
            if (livres.isEmpty()) {
                return new PlanoReprogramacao(
                        atrasada.getId(),
                        codigoAtrasada,
                        atrasada.getNome(),
                        ctx.motivo(),
                        ctx.diasAtraso(),
                        "O projeto não possui outras atividades disponíveis no cronograma para adiantamento.",
                        List.of());
            }

            ResultadoRecomendacao recomendacao = regraRecomendacao.recomendar(atrasada, livres, ctx);
            return new PlanoReprogramacao(
                    atrasada.getId(),
                    codigoAtrasada,
                    atrasada.getNome(),
                    ctx.motivo(),
                    ctx.diasAtraso(),
                    recomendacao.parecer(),
                    recomendacao.sugestoes());
        });
    }

    @SuppressWarnings("unchecked")
    public final void aplicarAdiantamento(UUID projetoId, UUID atrasadaId, UUID escolhidaId) {
        tx.executeWithoutResult(status -> {
            P projeto = carregarProjeto(projetoId);
            List<Atividade> atividades = projeto.listarAtividades();

            A atrasada = atividades.stream()
                    .filter(r -> r.getId() != null && r.getId().equals(atrasadaId))
                    .findFirst()
                    .map(r -> (A) r)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Atividade atrasada com ID %s não encontrada".formatted(atrasadaId)));

            A escolhida = atividades.stream()
                    .filter(r -> r.getId() != null && r.getId().equals(escolhidaId))
                    .findFirst()
                    .map(r -> (A) r)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Atividade adiantada com ID %s não encontrada".formatted(escolhidaId)));

            if (atrasada.equals(escolhida)) {
                throw new ConflitoException(
                        "%s é a própria atividade atrasada e não pode ser adiantada.".formatted(rotulo(escolhida)));
            }
            if (escolhida.estaIniciada()) {
                throw new ConflitoException(
                        "%s já está em execução: adiantar serve para atividades que ainda não começaram."
                                .formatted(rotulo(escolhida)));
            }
            List<A> candidatas = dependencias.buscarCandidatasIndependentes(atrasada);
            if (candidatas.stream().noneMatch(c -> escolhida.getId().equals(c.getId()))) {
                throw new ConflitoException(
                        "%s não pode ser adiantada para compensar %s: depende da atividade atrasada ou possui predecessoras obrigatórias pendentes."
                                .formatted(rotulo(escolhida), rotulo(atrasada)));
            }
            validarAdiantamento(atrasada, escolhida);
            double novaPosicao = calcularNovaPosicao(atividades, atrasada, escolhida);
            escolhida.moverParaLogoApos(atrasada, novaPosicao);
            salvarProjeto(projeto);
        });
    }

    private A identificarAtividadeAtrasada(List<A> atividades, UUID atividadeId) {
        if (atividadeId == null) {
            return atividades.get(0);
        }
        return atividades.stream()
                .filter(r -> r.getId() != null && r.getId().equals(atividadeId))
                .findFirst()
                .orElse(atividades.get(0));
    }

    private double calcularNovaPosicao(List<Atividade> ordenadas, Atividade atrasada, Atividade escolhida) {
        int idxAtrasada = ordenadas.indexOf(atrasada);
        Double posAtrasada = atrasada.getPosicao();
        Double proximaPosicao = (idxAtrasada + 1 < ordenadas.size())
                ? ordenadas.get(idxAtrasada + 1).getPosicao()
                : posAtrasada + 1000.0;

        if (idxAtrasada + 1 < ordenadas.size() && escolhida.equals(ordenadas.get(idxAtrasada + 1))) {
            proximaPosicao = (idxAtrasada + 2 < ordenadas.size())
                    ? ordenadas.get(idxAtrasada + 2).getPosicao()
                    : posAtrasada + 1000.0;
        }
        return (posAtrasada + proximaPosicao) / 2.0;
    }

    private static String rotulo(Atividade atividade) {
        return atividade.getCodigo() == null || atividade.getCodigo().isBlank()
                ? atividade.getNome()
                : atividade.getCodigo();
    }

    protected P carregarProjeto(UUID id) {
        return repositorio
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Projeto com ID %s não foi encontrado".formatted(id)));
    }

    protected void salvarProjeto(P projeto) {
        repositorio.save(projeto);
    }

    protected abstract ContextoAtraso montarContexto(P projeto, I input);

    protected void validarAdiantamento(A atrasada, A escolhida) {}
}
