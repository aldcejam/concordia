package br.com.concordia.apps.thesisflow.services.hot.medicao;

import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class RegraMetaPaginas implements IRegraCalculoProgresso<AtividadeThesisFlow> {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    @Override
    public void validarMedicao(AtividadeThesisFlow secao, MedicaoInput medicao) {
        if (medicao == null || medicao.quantidadeExecutada() == null) {
            throw new IllegalArgumentException("Informe a quantidade de páginas ou unidades concluídas.");
        }
        BigDecimal quantidade = medicao.quantidadeExecutada();
        if (quantidade.signum() < 0) {
            throw new IllegalArgumentException("A quantidade concluída não pode ser negativa.");
        }
        if (secao.isMedidaEmPaginas() && quantidade.compareTo(secao.getPaginasValidadas()) < 0) {
            throw new IllegalArgumentException(
                    "%s já tem %s páginas validadas pelo orientador; as páginas escritas não podem ficar abaixo disso."
                            .formatted(
                                    secao.getCodigo(),
                                    secao.getPaginasValidadas()
                                            .stripTrailingZeros()
                                            .toPlainString()));
        }
    }

    @Override
    public BigDecimal calcularPercentual(AtividadeThesisFlow secao, MedicaoInput medicao) {
        BigDecimal concluido = secao.isMedidaEmPaginas() ? secao.getPaginasValidadas() : medicao.quantidadeExecutada();
        return concluido
                .multiply(CEM)
                .divide(secao.getMetaQuantidade(), 2, RoundingMode.HALF_UP)
                .min(CEM.setScale(2, RoundingMode.HALF_UP));
    }

    @Override
    public BigDecimal calcularPeso(AtividadeThesisFlow secao, Projeto projeto) {
        if (secao == null || projeto == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = projeto.listarAtividades().stream()
                .filter(AtividadeThesisFlow.class::isInstance)
                .map(AtividadeThesisFlow.class::cast)
                .map(AtividadeThesisFlow::getPesoEstimado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return secao.getPesoEstimado().multiply(CEM).divide(total, 4, RoundingMode.HALF_UP);
    }
}
