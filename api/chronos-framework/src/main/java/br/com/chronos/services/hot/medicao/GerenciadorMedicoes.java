package br.com.chronos.services.hot.medicao;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionOperations;

public abstract class GerenciadorMedicoes<P extends Projeto, A extends Atividade> {

    private final IRegraCalculoProgresso<A> regraProgresso;
    private final GerenciadorDependencias dependencias;
    private final IRepositorioProjeto<P> repositorio;
    private final TransactionOperations tx;

    protected GerenciadorMedicoes(
            IRegraCalculoProgresso<A> regraProgresso,
            GerenciadorDependencias dependencias,
            IRepositorioProjeto<P> repositorio) {
        this(regraProgresso, dependencias, repositorio, TransactionOperations.withoutTransaction());
    }

    protected GerenciadorMedicoes(
            IRegraCalculoProgresso<A> regraProgresso,
            GerenciadorDependencias dependencias,
            IRepositorioProjeto<P> repositorio,
            TransactionOperations tx) {
        this.regraProgresso = regraProgresso;
        this.dependencias = dependencias;
        this.repositorio = repositorio;
        this.tx = tx == null ? TransactionOperations.withoutTransaction() : tx;
    }

    public final ComprovanteMedicao registrarMedicao(UUID projetoId, UUID atividadeId, MedicaoInput input) {
        return executarEmTransacao(() -> {
            P projeto = carregarProjeto(projetoId);
            A atividade = localizarAtividade(projeto, atividadeId);

            regraProgresso.validarMedicao(atividade, input);
            BigDecimal percentual = regraProgresso.calcularPercentual(atividade, input);

            if (iniciaExecucao(atividade, input, percentual)) {
                List<String> pendentes = dependencias.validarPrecedencias(atividade);
                if (!pendentes.isEmpty()) {
                    throw new ConflitoException(mensagemBloqueio(atividade, pendentes));
                }
            }

            Medicao medicao = atividade.registrarMedicao(
                    percentual,
                    input.quantidadeExecutada(),
                    input.observacao(),
                    input.motivoAtraso(),
                    input.diasAtraso());
            atividade.propagarAvanco(regraProgresso);
            salvarProjeto(projeto);

            boolean atrasada = detectarAtraso(atividade, OffsetDateTime.now());
            if (atrasada) {
                aoDetectarAtraso(atividade, medicao);
            }
            return new ComprovanteMedicao(
                    medicao.getId(),
                    atividade.getId(),
                    medicao.getPercentualExecutado(),
                    medicao.getQuantidadeExecutada(),
                    medicao.getRegistradaEm(),
                    atrasada);
        });
    }

    protected final <R> R executarEmTransacao(Supplier<R> acao) {
        return tx.execute(status -> acao.get());
    }

    @SuppressWarnings("unchecked")
    private A localizarAtividade(Projeto projeto, UUID atividadeId) {
        return projeto.listarAtividades().stream()
                .filter(r -> r.getId().equals(atividadeId))
                .findFirst()
                .map(r -> (A) r)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Atividade com ID %s não foi encontrada no projeto".formatted(atividadeId)));
    }

    protected P carregarProjeto(UUID id) {
        return repositorio
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Projeto com ID %s não foi encontrado".formatted(id)));
    }

    protected void salvarProjeto(P projeto) {
        repositorio.save(projeto);
    }

    protected boolean iniciaExecucao(A atividade, MedicaoInput input, BigDecimal percentual) {
        return Atividade.indicaExecucao(percentual, input.quantidadeExecutada());
    }

    protected abstract String mensagemBloqueio(A atividade, List<String> predecessorasPendentes);

    protected abstract boolean detectarAtraso(A atividade, OffsetDateTime referencia);

    protected void aoDetectarAtraso(A atividade, Medicao medicao) {}
}
