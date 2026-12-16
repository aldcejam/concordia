package br.com.chronos.services.hot.medicao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import java.math.BigDecimal;

/** Strategy (PV2): regra de validação, cálculo de avanço e cálculo de peso relativo da atividade. */
public interface IRegraCalculoProgresso<TipoAtividade extends Atividade> {
    void validarMedicao(TipoAtividade atividade, MedicaoInput medicao);

    BigDecimal calcularPercentual(TipoAtividade atividade, MedicaoInput medicao);

    BigDecimal calcularPeso(TipoAtividade atividade, Projeto projeto);
}
