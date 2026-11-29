package br.com.concordia.apps.devflow.services.hot.medicao;

import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * ConcreteStrategy (PV2) do DevFlow: avanço pelas horas consumidas sobre as estimadas, peso pela fração de story
 * points do projeto, e 100% somente com os critérios de aceite atendidos.
 */
public class RegraStoryPoints implements IRegraCalculoProgresso<AtividadeDevFlow> {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    /** Sem os critérios de aceite, um item não passa disto, mesmo que as horas estimadas tenham se esgotado. */
    public static final BigDecimal LIMITE_SEM_ACEITE = new BigDecimal("99.00");

    @Override
    public void validarMedicao(AtividadeDevFlow item, MedicaoInput medicao) {
        if (medicao == null || medicao.quantidadeExecutada() == null) {
            throw new IllegalArgumentException("Informe as horas consumidas no item.");
        }
        if (medicao.quantidadeExecutada().signum() < 0) {
            throw new IllegalArgumentException("Horas consumidas não podem ser negativas.");
        }
    }

    /** {@code quantidadeExecutada} é o total de horas consumidas até agora, não o incremento. */
    @Override
    public BigDecimal calcularPercentual(AtividadeDevFlow item, MedicaoInput medicao) {
        if (item.isCriteriosAtendidos()) {
            return CEM.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal percentual =
                medicao.quantidadeExecutada().multiply(CEM).divide(item.getHorasEstimadas(), 2, RoundingMode.HALF_UP);
        return percentual.min(LIMITE_SEM_ACEITE);
    }

    @Override
    public BigDecimal calcularPeso(AtividadeDevFlow item, Projeto projeto) {
        if (item == null || projeto == null) {
            return BigDecimal.ZERO;
        }
        int total = projeto.listarAtividades().stream()
                .filter(AtividadeDevFlow.class::isInstance)
                .map(AtividadeDevFlow.class::cast)
                .mapToInt(AtividadeDevFlow::getStoryPoints)
                .sum();
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(item.getStoryPoints())
                .multiply(CEM)
                .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }
}
