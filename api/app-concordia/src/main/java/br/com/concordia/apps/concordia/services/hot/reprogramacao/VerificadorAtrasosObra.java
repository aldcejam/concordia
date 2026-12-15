package br.com.concordia.apps.concordia.services.hot.reprogramacao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.VerificadorAtrasosERecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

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
        Integer dias = input.diasAtraso();
        if (dias == null && input.etapaId() != null) {
            dias = projeto.listarAtividades().stream()
                    .filter(etapa -> input.etapaId().equals(etapa.getId()))
                    .findFirst()
                    .map(etapa -> estimarDiasDeAtraso(etapa, OffsetDateTime.now()))
                    .orElse(null);
        }
        return new ContextoAtraso(input.etapaId(), input.motivo(), dias);
    }

    @Override
    protected void validarAdiantamento(AtividadeObra atrasada, AtividadeObra escolhida) {
        BigDecimal executado = escolhida.obterPercentualAtual();
        if (executado.signum() > 0) {
            throw new ConflitoException(
                    "%s já está em execução (%s%%). Adiantar serve para etapas que ainda não começaram."
                            .formatted(
                                    escolhida.getCodigo(),
                                    executado.stripTrailingZeros().toPlainString()));
        }
    }

    private static Integer estimarDiasDeAtraso(Atividade etapa, OffsetDateTime agora) {
        int alem = etapa.diasAlemDoPrazo(agora);
        if (alem > 0) {
            return alem;
        }
        BigDecimal decorrido = etapa.fracaoDoPrazoDecorrida(agora);
        if (decorrido == null || etapa.getPrazoEsperadoDias() == null) {
            return null;
        }
        BigDecimal falta = decorrido.multiply(BigDecimal.valueOf(100)).subtract(etapa.obterPercentualAtual());
        if (falta.signum() <= 0) {
            return 0;
        }
        return falta.multiply(BigDecimal.valueOf(etapa.getPrazoEsperadoDias()))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .intValue();
    }
}
