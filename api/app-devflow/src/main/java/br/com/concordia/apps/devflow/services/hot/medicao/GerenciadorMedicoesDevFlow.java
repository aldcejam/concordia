package br.com.concordia.apps.devflow.services.hot.medicao;

import br.com.chronos.entities.Medicao;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.ComprovanteMedicao;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

public class GerenciadorMedicoesDevFlow extends GerenciadorMedicoes<ProjetoDevFlow, AtividadeDevFlow> {

    private final IProjetoSoftwareRepository repository;
    private final TransactionOperations tx;

    public GerenciadorMedicoesDevFlow(
            IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso,
            GerenciadorDependencias etapas,
            IProjetoSoftwareRepository repository,
            TransactionOperations tx) {
        super(regraProgresso, etapas, tx);
        this.repository = repository;
        this.tx = tx == null ? TransactionOperations.withoutTransaction() : tx;
    }

    public ComprovanteMedicao marcarCriterios(UUID projetoId, UUID itemId, boolean atendidos) {
        return tx.execute(status -> {
            AtividadeDevFlow item = localizarItem(carregarProjeto(projetoId), itemId);
            boolean anterior = item.isCriteriosAtendidos();
            item.marcarCriterios(atendidos);
            List<Medicao> medicoes = item.getMedicoes();
            Medicao ultima = medicoes.isEmpty() ? null : medicoes.get(medicoes.size() - 1);
            String nota = atendidos ? "Critérios de aceite atendidos." : "Critérios de aceite pendentes.";
            try {
                return registrarMedicao(
                        projetoId,
                        itemId,
                        new MedicaoInput(
                                null,
                                item.horasConsumidas(),
                                nota,
                                ultima == null ? null : ultima.getMotivoAtraso(),
                                ultima == null ? null : ultima.getDiasAtraso()));
            } catch (RuntimeException ex) {
                item.marcarCriterios(anterior);
                throw ex;
            }
        });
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

    private static AtividadeDevFlow localizarItem(ProjetoDevFlow projeto, UUID itemId) {
        return projeto.getItensBacklog().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() ->
                        new EntityNotFoundException("Item com ID %s não foi encontrado no projeto".formatted(itemId)));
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
