package br.com.concordia.apps.devflow.services.hot.medicao;

import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

public class GerenciadorMedicoesDevFlow extends GerenciadorMedicoes<ProjetoDevFlow, AtividadeDevFlow> {

    private final IProjetoSoftwareRepository repository;

    public GerenciadorMedicoesDevFlow(
            IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso,
            GerenciadorDependencias etapas,
            IProjetoSoftwareRepository repository,
            TransactionOperations tx) {
        super(regraProgresso, etapas, tx);
        this.repository = repository;
    }

    @Override
    protected boolean iniciaExecucao(AtividadeDevFlow item, MedicaoInput input, BigDecimal percentual) {
        return input.quantidadeExecutada().signum() > 0;
    }

    @Override
    protected String mensagemBloqueio(AtividadeDevFlow item, List<String> predecessorasPendentes) {
        return "%s está bloqueado por %s: termine esses itens antes de apontar horas nele."
                .formatted(item.getCodigo(), String.join(", ", predecessorasPendentes));
    }

    @Override
    protected boolean detectarAtraso(AtividadeDevFlow item, OffsetDateTime referencia) {
        boolean estourouEstimativa = !item.isCriteriosAtendidos()
                && item.getHorasEstimadas() != null
                && item.horasConsumidas().compareTo(item.getHorasEstimadas()) > 0;
        return estourouEstimativa || item.estaAtrasada(referencia);
    }

    @Override
    protected ProjetoDevFlow carregarProjeto(UUID id) {
        return repository
                .findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Projeto de software com ID %s não foi encontrado".formatted(id)));
    }

    @Override
    protected void salvarProjeto(ProjetoDevFlow projeto) {
        repository.save(projeto);
    }
}
