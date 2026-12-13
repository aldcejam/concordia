package br.com.concordia.apps.concordia.services.hot.medicao;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public class RegraFinanceiraObra implements IRegraCalculoProgresso<AtividadeObra> {
    private static final BigDecimal CEM = BigDecimal.valueOf(100);
    public static final BigDecimal LIMITE_ACRESCIMO = new BigDecimal("1.25");
    public static final BigDecimal TOLERANCIA_PERCENTUAL = BigDecimal.ONE;

    @Override
    public void validarMedicao(AtividadeObra etapa, MedicaoInput medicao) {
        if (medicao == null || medicao.quantidadeExecutada() == null) {
            throw new IllegalArgumentException("Informe a quantidade executada acumulada da etapa.");
        }
        BigDecimal quantidade = medicao.quantidadeExecutada();
        BigDecimal percentualInformado = medicao.percentualExecutado();
        if (quantidade.signum() < 0) {
            throw new IllegalArgumentException("Quantidade executada não pode ser negativa.");
        }
        if (percentualInformado != null
                && (percentualInformado.signum() < 0 || percentualInformado.compareTo(CEM) > 0)) {
            throw new IllegalArgumentException("Percentual executado deve estar entre 0 e 100.");
        }

        List<Medicao> anteriores = etapa.getMedicoes();
        if (!anteriores.isEmpty()) {
            BigDecimal ultima = anteriores.get(anteriores.size() - 1).getQuantidadeExecutada();
            if (ultima != null && quantidade.compareTo(ultima) < 0) {
                throw new IllegalArgumentException(
                        "A medição é acumulada: %s já tem %s %s medidos e a nova quantidade não pode ser menor. Reduções são glosas."
                                .formatted(rotulo(etapa), texto(ultima), unidade(etapa)));
            }
        }

        BigDecimal orcada = etapa.getQuantidadeOrcada();
        if (orcada == null || orcada.signum() == 0) {
            if (percentualInformado == null) {
                throw new IllegalArgumentException(
                        "%s não tem quantidade orçada: informe o percentual executado.".formatted(rotulo(etapa)));
            }
            return;
        }
        BigDecimal limite = orcada.multiply(LIMITE_ACRESCIMO);
        if (quantidade.compareTo(limite) > 0) {
            throw new IllegalArgumentException(
                    "%s: %s %s passa do acréscimo de 25%% sobre os %s orçados (limite de %s). Formalize um termo aditivo antes de medir."
                            .formatted(rotulo(etapa), texto(quantidade), unidade(etapa), texto(orcada), texto(limite)));
        }
        if (percentualInformado != null) {
            BigDecimal pelaQuantidade = percentualPelaQuantidade(quantidade, orcada);
            if (percentualInformado.subtract(pelaQuantidade).abs().compareTo(TOLERANCIA_PERCENTUAL) > 0) {
                throw new IllegalArgumentException(
                        "O percentual informado (%s%%) não confere com a quantidade medida: %s de %s %s são %s%%."
                                .formatted(
                                        texto(percentualInformado),
                                        texto(quantidade),
                                        texto(orcada),
                                        unidade(etapa),
                                        texto(pelaQuantidade)));
            }
        }
    }

    @Override
    public BigDecimal calcularPercentual(AtividadeObra etapa, MedicaoInput medicao) {
        BigDecimal orcada = etapa.getQuantidadeOrcada();
        if (orcada == null || orcada.signum() == 0) {
            return medicao.percentualExecutado();
        }
        return percentualPelaQuantidade(medicao.quantidadeExecutada(), orcada);
    }

    @Override
    public BigDecimal calcularPeso(AtividadeObra etapa, Projeto projeto) {
        if (etapa == null || etapa.getValorTotalOrcado() == null || projeto == null) {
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
        return etapa.getValorTotalOrcado().multiply(CEM).divide(totalOrcado, 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal percentualPelaQuantidade(BigDecimal quantidade, BigDecimal orcada) {
        return quantidade
                .multiply(CEM)
                .divide(orcada, 2, RoundingMode.HALF_UP)
                .min(CEM.setScale(2, RoundingMode.HALF_UP));
    }

    private static String rotulo(AtividadeObra etapa) {
        return etapa.getCodigo() == null ? etapa.getNome() : etapa.getCodigo() + " " + etapa.getNome();
    }

    private static String unidade(AtividadeObra etapa) {
        return etapa.getUnidadeOrcamento() == null ? "" : etapa.getUnidadeOrcamento();
    }

    private static String texto(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString();
    }
}
