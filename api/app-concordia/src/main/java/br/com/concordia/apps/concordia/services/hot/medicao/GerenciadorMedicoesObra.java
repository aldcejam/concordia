package br.com.concordia.apps.concordia.services.hot.medicao;

import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.GerenciadorMedicoes;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.support.TransactionOperations;

public class GerenciadorMedicoesObra extends GerenciadorMedicoes<ProjetoObra, AtividadeObra> {
    public static final BigDecimal TOLERANCIA_ATRASO_FISICO = BigDecimal.TEN;

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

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
    protected boolean iniciaExecucao(AtividadeObra etapa, MedicaoInput input, BigDecimal percentual) {
        return percentual.signum() > 0 || input.quantidadeExecutada().signum() > 0;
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
}
