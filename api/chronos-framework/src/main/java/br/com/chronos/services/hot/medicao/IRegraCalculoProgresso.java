package br.com.chronos.services.hot.medicao;

import java.math.BigDecimal;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;

/** Strategy (PV2): regra de validação, cálculo de avanço e cálculo de peso relativo da atividade. */
public interface IRegraCalculoProgresso<A extends Atividade> {
    void validarMedicao(A atividade, MedicaoInput medicao);

    BigDecimal calcularPercentual(A atividade, MedicaoInput medicao);

    BigDecimal calcularPeso(A atividade, Projeto projeto);
}
