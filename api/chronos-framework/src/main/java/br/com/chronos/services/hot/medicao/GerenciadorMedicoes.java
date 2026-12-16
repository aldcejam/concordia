package br.com.chronos.services.hot.medicao;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.port.IRepositorioProjeto;
import br.com.chronos.services.frozen.acesso.AcessoProjeto;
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

/**
 * Template Method da medição: {@link #registrarMedicao} fixa a ordem (validar, calcular, checar precedências ao iniciar
 * a execução, registrar, propagar, gravar, detectar atraso) e chama a regra de progresso (Strategy) e os hot spots
 * abaixo. O critério de início de execução é do núcleo ({@link Atividade#indicaExecucao}) e não pode ser trocado.
 */
public abstract class GerenciadorMedicoes<TipoProjeto extends Projeto, TipoAtividade extends Atividade> {

    private final IRegraCalculoProgresso<TipoAtividade> regraProgresso;
    private final GerenciadorDependencias dependencias;
    private final AcessoProjeto<TipoProjeto, TipoAtividade> acesso;
    private final TransactionOperations tx;

    protected GerenciadorMedicoes(
            IRegraCalculoProgresso<TipoAtividade> regraProgresso,
            GerenciadorDependencias dependencias,
            IRepositorioProjeto<TipoProjeto> repositorio) {
        this(regraProgresso, dependencias, repositorio, TransactionOperations.withoutTransaction());
    }

    protected GerenciadorMedicoes(
            IRegraCalculoProgresso<TipoAtividade> regraProgresso,
            GerenciadorDependencias dependencias,
            IRepositorioProjeto<TipoProjeto> repositorio,
            TransactionOperations tx) {
        this.regraProgresso = regraProgresso;
        this.dependencias = dependencias;
        this.acesso = new AcessoProjeto<>(
                repositorio, AcessoProjeto.tipoAtividadeDeclarado(getClass(), GerenciadorMedicoes.class, 1));
        this.tx = tx == null ? TransactionOperations.withoutTransaction() : tx;
    }

    public final ComprovanteMedicao registrarMedicao(UUID projetoId, UUID atividadeId, MedicaoInput input) {
        return executarEmTransacao(() -> {
            TipoProjeto projeto = carregarProjeto(projetoId);
            TipoAtividade atividade = acesso.buscarAtividade(projeto, atividadeId)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Atividade com ID %s não foi encontrada no projeto".formatted(atividadeId)));

            regraProgresso.validarMedicao(atividade, input);
            BigDecimal percentual = regraProgresso.calcularPercentual(atividade, input);

            if (Atividade.indicaExecucao(percentual, input.quantidadeExecutada())) {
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
            acesso.salvar(projeto);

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

    protected final <TipoResultado> TipoResultado executarEmTransacao(Supplier<TipoResultado> acao) {
        return tx.execute(status -> acao.get());
    }

    /** Para operações próprias da aplicação que antes leem o projeto, como marcar critérios ou validar páginas. */
    protected final TipoProjeto carregarProjeto(UUID id) {
        return acesso.carregar(id);
    }

    protected abstract String mensagemBloqueio(TipoAtividade atividade, List<String> predecessorasPendentes);

    protected abstract boolean detectarAtraso(TipoAtividade atividade, OffsetDateTime referencia);

    protected void aoDetectarAtraso(TipoAtividade atividade, Medicao medicao) {}
}
