package br.com.concordia.apps.devflow.services.hot.medicao;

import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

/** Template Method Concreto: conecta o fluxo de medição do núcleo à persistência do ProjetoDevFlow. */
public class GerenciadorMedicoesDevFlow extends GerenciadorMedicoes<AtividadeDevFlow> {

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
    protected Projeto carregarProjeto(UUID id) {
        return repository
                .findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Projeto de software com ID %s não foi encontrado".formatted(id)));
    }

    @Override
    protected void salvarProjeto(Projeto projeto) {
        repository.save((ProjetoDevFlow) projeto);
    }
}
