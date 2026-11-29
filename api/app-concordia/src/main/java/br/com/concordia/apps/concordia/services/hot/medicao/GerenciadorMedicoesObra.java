package br.com.concordia.apps.concordia.services.hot.medicao;

import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

/** Template Method Concreto: conecta o fluxo de medição do núcleo à persistência de ProjetoObra. */
public class GerenciadorMedicoesObra extends GerenciadorMedicoes<AtividadeObra> {

    private final IObraRepository obraRepository;

    public GerenciadorMedicoesObra(
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorDependencias etapas,
            IObraRepository obraRepository) {
        super(regraProgresso, etapas);
        this.obraRepository = obraRepository;
    }

    public GerenciadorMedicoesObra(
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorDependencias etapas,
            IObraRepository obraRepository,
            TransactionOperations tx) {
        super(regraProgresso, etapas, tx);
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
}
