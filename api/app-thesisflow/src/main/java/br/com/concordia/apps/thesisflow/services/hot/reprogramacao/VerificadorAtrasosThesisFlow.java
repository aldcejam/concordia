package br.com.concordia.apps.thesisflow.services.hot.reprogramacao;

import br.com.chronos.infra.exceptions.ConflitoException;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.chronos.services.hot.reprogramacao.VerificadorAtrasosERecomendacao;
import br.com.chronos.services.hot.reprogramacao.dtos.ContextoAtraso;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.AtrasoPesquisaInput;
import java.time.OffsetDateTime;
import org.springframework.transaction.support.TransactionOperations;

public class VerificadorAtrasosThesisFlow
        extends VerificadorAtrasosERecomendacao<ProjetoThesisFlow, AtividadeThesisFlow, AtrasoPesquisaInput> {

    public VerificadorAtrasosThesisFlow(
            IRegraRecomendacaoAdiantamento<AtividadeThesisFlow> regraRecomendacao,
            GerenciadorDependencias etapas,
            IProjetoPesquisaRepository repository,
            TransactionOperations tx) {
        super(regraRecomendacao, etapas, repository, tx);
    }

    @Override
    protected ContextoAtraso montarContexto(ProjetoThesisFlow projeto, AtrasoPesquisaInput input) {
        Integer dias = input.diasAtraso();
        if (dias == null && input.capituloId() != null) {
            dias = projeto.getCapitulos().stream()
                    .filter(secao -> input.capituloId().equals(secao.getId()))
                    .findFirst()
                    .map(secao -> secao.diasAlemDoPrazo(OffsetDateTime.now()))
                    .orElse(null);
        }
        return new ContextoAtraso(input.capituloId(), input.motivo(), dias);
    }

    @Override
    protected void validarAdiantamento(AtividadeThesisFlow atrasada, AtividadeThesisFlow escolhida) {
        if (!escolhida.isSecaoTeoricaIndependente()) {
            throw new ConflitoException(
                    "%s depende de coleta empírica, comitê ou cluster: adiantá-la não compensa o atraso de %s."
                            .formatted(escolhida.getCodigo(), atrasada.getCodigo()));
        }
    }
}
