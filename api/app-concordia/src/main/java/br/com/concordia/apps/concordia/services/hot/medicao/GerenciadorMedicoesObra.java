package br.com.concordia.apps.concordia.services.hot.medicao;

import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.transaction.support.TransactionOperations;

public class GerenciadorMedicoesObra extends GerenciadorMedicoes<ProjetoObra, AtividadeObra> {
    public static final BigDecimal TOLERANCIA_ATRASO_FISICO = BigDecimal.TEN;

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    public GerenciadorMedicoesObra(
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorDependencias etapas,
            IObraRepository obraRepository) {
        super(regraProgresso, etapas, obraRepository);
    }

    public GerenciadorMedicoesObra(
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorDependencias etapas,
            IObraRepository obraRepository,
            TransactionOperations tx) {
        super(regraProgresso, etapas, obraRepository, tx);
    }

    @Override
    protected String mensagemBloqueio(AtividadeObra etapa, List<String> predecessorasPendentes) {
        return "%s ainda não pode ser medida: os serviços %s precisam terminar antes. Conclua-os ou ajuste as dependências."
                .formatted(
                        etapa.getCodigo() == null ? etapa.getNome() : etapa.getCodigo(),
                        String.join(", ", predecessorasPendentes));
    }

    @Override
    protected boolean detectarAtraso(AtividadeObra etapa, OffsetDateTime referencia) {
        if (etapa.estaAtrasada(referencia)) {
            return true;
        }
        BigDecimal decorrido = etapa.fracaoDoPrazoDecorrida(referencia);
        if (decorrido == null) {
            return false;
        }
        BigDecimal previsto = decorrido.multiply(CEM);
        return previsto.subtract(etapa.obterPercentualAtual()).compareTo(TOLERANCIA_ATRASO_FISICO) > 0;
    }
}
