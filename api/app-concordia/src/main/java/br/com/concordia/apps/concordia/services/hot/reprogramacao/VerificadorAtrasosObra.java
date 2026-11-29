package br.com.concordia.apps.concordia.services.hot.reprogramacao;

import br.com.chronos.entities.hierarquia.Projeto;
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
public class VerificadorAtrasosObra extends VerificadorAtrasosERecomendacao<AtividadeObra> {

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
    protected Projeto carregarProjeto(UUID id) {
        return obraRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id)));
    }

    @Override
    protected void salvarProjeto(Projeto projeto) {
        obraRepository.save((ProjetoObra) projeto);
    }

    @Override
    protected ContextoAtraso montarContexto(Projeto projeto, Object input) {
        if (input instanceof SugestaoAtrasoInput sugestaoInput) {
            return new ContextoAtraso(sugestaoInput.etapaId(), sugestaoInput.motivo(), sugestaoInput.diasAtraso());
        }
        throw new IllegalArgumentException("Contexto de atraso inválido para ProjetoObra.");
    }
}
