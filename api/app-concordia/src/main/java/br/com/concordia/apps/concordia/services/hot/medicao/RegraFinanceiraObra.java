package br.com.concordia.apps.concordia.services.hot.medicao;

import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** ConcreteStrategy (PV2): cálculo de avanço informado em campo e peso financeiro pelo valor total orçado. */
public class RegraFinanceiraObra implements IRegraCalculoProgresso<AtividadeObra> {
    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    @Override
    public void validarMedicao(AtividadeObra recurso, MedicaoInput medicao) {
        if (medicao == null || medicao.percentualExecutado() == null || medicao.quantidadeExecutada() == null) {
            throw new IllegalArgumentException("Percentual e quantidade executada são obrigatórios.");
        }
        if (medicao.percentualExecutado().signum() < 0
                || medicao.percentualExecutado().compareTo(CEM) > 0) {
            throw new IllegalArgumentException("Percentual executado deve estar entre 0 e 100.");
        }
        if (medicao.quantidadeExecutada().signum() < 0) {
            throw new IllegalArgumentException("Quantidade executada não pode ser negativa.");
        }
    }

    @Override
    public BigDecimal calcularPercentual(AtividadeObra recurso, MedicaoInput medicao) {
        return medicao.percentualExecutado();
    }

    @Override
    public BigDecimal calcularPeso(AtividadeObra recurso, Projeto projeto) {
        if (recurso == null || recurso.getValorTotalOrcado() == null || projeto == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal totalOrcado = projeto.listarAtividades().stream()
                .filter(AtividadeObra.class::isInstance)
                .map(AtividadeObra.class::cast)
                .map(AtividadeObra::getValorTotalOrcado)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalOrcado.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return recurso.getValorTotalOrcado().multiply(CEM).divide(totalOrcado, 4, RoundingMode.HALF_UP);
    }
}
