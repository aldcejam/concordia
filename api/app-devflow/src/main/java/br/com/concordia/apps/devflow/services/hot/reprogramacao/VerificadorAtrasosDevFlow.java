package br.com.concordia.apps.devflow.services.hot.reprogramacao;

import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.VerificadorAtrasosERecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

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

    public static final int HORAS_POR_DIA = 8;

    @Override
    protected ContextoAtraso montarContexto(ProjetoDevFlow projeto, AtrasoSprintInput input) {
        Integer dias = input.diasAtraso();
        if (dias == null && input.itemId() != null) {
            dias = projeto.getItensBacklog().stream()
                    .filter(item -> input.itemId().equals(item.getId()))
                    .findFirst()
                    .map(item -> estimarDiasDeAtraso(item, OffsetDateTime.now()))
                    .orElse(null);
        }
        return new ContextoAtraso(input.itemId(), input.motivo(), dias);
    }

    @Override
    protected void validarAdiantamento(AtividadeDevFlow atrasado, AtividadeDevFlow escolhido) {
        if (escolhido.isCriteriosAtendidos()) {
            throw new ConflitoException("%s já está pronto: não há o que adiantar.".formatted(escolhido.getCodigo()));
        }
        if (escolhido.horasConsumidas().signum() > 0) {
            throw new ConflitoException("%s já está em andamento: adiantar serve para itens que ainda não começaram."
                    .formatted(escolhido.getCodigo()));
        }
        int velocity = ((ProjetoDevFlow) escolhido.getProjeto()).getVelocityPontos();
        if (escolhido.getStoryPoints() > velocity) {
            throw new ConflitoException("%s tem %d pontos e não cabe na velocity de %d pontos da sprint."
                    .formatted(escolhido.getCodigo(), escolhido.getStoryPoints(), velocity));
        }
    }

    private static Integer estimarDiasDeAtraso(AtividadeDevFlow item, OffsetDateTime agora) {
        int alemDoPrazo = item.diasAlemDoPrazo(agora);
        if (alemDoPrazo > 0) {
            return alemDoPrazo;
        }
        if (item.getHorasEstimadas() == null) {
            return null;
        }
        BigDecimal excedente = item.horasConsumidas().subtract(item.getHorasEstimadas());
        if (excedente.signum() <= 0) {
            return 0;
        }
        return excedente
                .divide(BigDecimal.valueOf(HORAS_POR_DIA), 0, RoundingMode.CEILING)
                .intValue();
    }
}
