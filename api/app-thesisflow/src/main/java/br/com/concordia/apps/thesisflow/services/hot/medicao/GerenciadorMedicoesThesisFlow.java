package br.com.concordia.apps.thesisflow.services.hot.medicao;

import br.com.chronos.entities.Medicao;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import jakarta.annotation.Nullable;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

public class GerenciadorMedicoesThesisFlow extends GerenciadorMedicoes<ProjetoThesisFlow, AtividadeThesisFlow> {
    public static final BigDecimal TOLERANCIA_RITMO = new BigDecimal("15");

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final IProjetoPesquisaRepository repository;
    private final TransactionOperations tx;

    public GerenciadorMedicoesThesisFlow(
            IRegraCalculoProgresso<AtividadeThesisFlow> regraProgresso,
            GerenciadorDependencias dependencias,
            IProjetoPesquisaRepository repository,
            TransactionOperations tx) {
        super(regraProgresso, dependencias, tx);
        this.repository = repository;
        this.tx = tx == null ? TransactionOperations.withoutTransaction() : tx;
    }

    public ComprovanteMedicao validarPaginas(
            UUID projetoId, UUID secaoId, BigDecimal paginasValidadas, @Nullable String observacao) {
        return tx.execute(status -> {
            AtividadeThesisFlow secao = localizarSecao(carregarProjeto(projetoId), secaoId);
            if (paginasValidadas == null) {
                throw new IllegalArgumentException("Informe o total de páginas validadas pelo orientador.");
            }
            secao.registrarPaginasValidadas(paginasValidadas);
            List<Medicao> medicoes = secao.getMedicoes();
            Medicao ultima = medicoes.isEmpty() ? null : medicoes.get(medicoes.size() - 1);
            String nota = "Orientador validou %s de %s páginas."
                    .formatted(
                            paginasValidadas.stripTrailingZeros().toPlainString(),
                            secao.quantidadeExecutadaAtual()
                                    .stripTrailingZeros()
                                    .toPlainString());
            return registrarMedicao(
                    projetoId,
                    secaoId,
                    new MedicaoInput(
                            null,
                            secao.quantidadeExecutadaAtual(),
                            observacao == null || observacao.isBlank() ? nota : nota + " " + observacao.trim(),
                            ultima == null ? null : ultima.getMotivoAtraso(),
                            ultima == null ? null : ultima.getDiasAtraso()));
        });
    }

    @Override
    protected boolean iniciaExecucao(AtividadeThesisFlow secao, MedicaoInput input, BigDecimal percentual) {
        return input.quantidadeExecutada().signum() > 0;
    }

    @Override
    protected String mensagemBloqueio(AtividadeThesisFlow secao, List<String> predecessorasPendentes) {
        return "Seção bloqueada: aguarda %s. Conclua as predecessoras antes de apontar avanço em %s."
                .formatted(String.join(", ", predecessorasPendentes), secao.getCodigo());
    }

    @Override
    protected boolean detectarAtraso(AtividadeThesisFlow secao, OffsetDateTime referencia) {
        if (secao.estaAtrasada(referencia)) {
            return true;
        }
        BigDecimal decorrido = secao.fracaoDoPrazoDecorrida(referencia);
        if (decorrido == null || secao.getMetaQuantidade().signum() == 0) {
            return false;
        }
        BigDecimal realizado = secao.quantidadeExecutadaAtual()
                .multiply(CEM)
                .divide(secao.getMetaQuantidade(), 2, RoundingMode.HALF_UP);
        return decorrido.multiply(CEM).subtract(realizado).compareTo(TOLERANCIA_RITMO) > 0;
    }

    private static AtividadeThesisFlow localizarSecao(ProjetoThesisFlow projeto, UUID secaoId) {
        return projeto.getCapitulos().stream()
                .filter(s -> s.getId().equals(secaoId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Seção com ID %s não foi encontrada no projeto".formatted(secaoId)));
    }

    @Override
    protected ProjetoThesisFlow carregarProjeto(UUID id) {
        return repository
                .findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Projeto de pesquisa com ID %s não foi encontrado".formatted(id)));
    }

    @Override
    protected void salvarProjeto(ProjetoThesisFlow projeto) {
        repository.save(projeto);
    }
}
