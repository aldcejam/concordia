package br.com.concordia.apps.concordia.services.hot.reprogramacao;

import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.VerificadorAtrasosERecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import jakarta.persistence.EntityNotFoundException;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

/** Template Method Concreto: fornece a persistência e o contexto de atraso da obra. */
public class VerificadorAtrasosObra
        extends VerificadorAtrasosERecomendacao<ProjetoObra, AtividadeObra, SugestaoAtrasoInput> {

    private final IObraRepository obraRepository;

    public VerificadorAtrasosObra(
            IRegraRecomendacaoAdiantamento<AtividadeObra> regraRecomendacao,
            GerenciadorDependencias etapas,
            IObraRepository obraRepository) {
        super(regraRecomendacao, etapas);
        this.obraRepository = obraRepository;
    }

    public VerificadorAtrasosObra(
            IRegraRecomendacaoAdiantamento<AtividadeObra> regraRecomendacao,
            GerenciadorDependencias etapas,
            IObraRepository obraRepository,
            TransactionOperations tx) {
        super(regraRecomendacao, etapas, tx);
        this.obraRepository = obraRepository;
    }

    @Override
    protected ProjetoObra carregarProjeto(UUID id) {
        return obraRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id)));
    }

    @Override
    protected void salvarProjeto(ProjetoObra projeto) {
        obraRepository.save(projeto);
    }

    @Override
    protected ContextoAtraso montarContexto(ProjetoObra projeto, SugestaoAtrasoInput input) {
        return new ContextoAtraso(input.etapaId(), input.motivo(), input.diasAtraso());
    }
}
