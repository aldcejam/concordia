package br.com.concordia.apps.devflow.services.hot.reprogramacao;

import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.VerificadorAtrasosERecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
import jakarta.persistence.EntityNotFoundException;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

/** Template Method Concreto: persistência do ProjetoDevFlow e contexto do atraso na sprint. */
public class VerificadorAtrasosDevFlow
        extends VerificadorAtrasosERecomendacao<ProjetoDevFlow, AtividadeDevFlow, AtrasoSprintInput> {

    private final IProjetoSoftwareRepository repository;

    public VerificadorAtrasosDevFlow(
            IRegraRecomendacaoAdiantamento<AtividadeDevFlow> regraRecomendacao,
            GerenciadorDependencias etapas,
            IProjetoSoftwareRepository repository,
            TransactionOperations tx) {
        super(regraRecomendacao, etapas, tx);
        this.repository = repository;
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

    @Override
    protected ContextoAtraso montarContexto(ProjetoDevFlow projeto, AtrasoSprintInput input) {
        return new ContextoAtraso(input.itemId(), input.motivo(), input.diasAtraso());
    }
}
