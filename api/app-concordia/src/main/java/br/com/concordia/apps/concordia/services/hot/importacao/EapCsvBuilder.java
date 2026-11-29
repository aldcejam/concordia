package br.com.concordia.apps.concordia.services.hot.importacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.entities.hierarquia.Cronograma;
import br.com.chronos.exceptions.ConflitoException;
import br.com.chronos.services.hot.importacao.ICronogramaBuilder;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.LinhaImportacao;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** ConcreteBuilder: importa a EAP em CSV para uma ProjetoObra existente com Agrupamento e AtividadeObra. */
public class EapCsvBuilder implements ICronogramaBuilder {
    private static final double INTERVALO_POSICAO = 1000.0;

    private final ProjetoObra obra;
    private final List<LinhaImportacao> linhas;
    private int itensCriados;

    public EapCsvBuilder(ProjetoObra obra, List<LinhaImportacao> linhas) {
        this.obra = obra;
        this.linhas = linhas;
    }

    @Override
    public void buildCabecalhoProjeto() {
        if (!obra.getCronogramas().isEmpty()) {
            throw new ConflitoException("A obra com ID %s já possui uma EAP cadastrada.".formatted(obra.getId()));
        }
    }

    @Override
    public void buildArvoreCronogramas() {
        Map<String, Cronograma> itensPorNumero = new HashMap<>();
        int posicao = 1;
        for (var linha : linhas) {
            var componente = criarComponente(linha, itensPorNumero, posicao++);
            itensPorNumero.put(linha.item(), componente);
        }
        this.itensCriados = itensPorNumero.size();
    }

    @Override
    public ProjetoObra getProjetoEstruturado() {
        return obra;
    }

    public int getItensCriados() {
        return itensCriados;
    }

    private Cronograma criarComponente(LinhaImportacao linha, Map<String, Cronograma> itensPorNumero, int posicao) {
        if (itensPorNumero.containsKey(linha.item())) {
            throw new IllegalArgumentException(
                    "Linha %d: item %s está duplicado.".formatted(linha.numeroLinha(), linha.item()));
        }

        Agrupamento pai = null;
        var numeroPai = numeroDoPai(linha.item());
        if (numeroPai != null) {
            var candidatoPai = itensPorNumero.get(numeroPai);
            if (candidatoPai == null) {
                throw new IllegalArgumentException("Linha %d: item pai %s do item %s não foi encontrado antes dele."
                        .formatted(linha.numeroLinha(), numeroPai, linha.item()));
            }
            if (!(candidatoPai instanceof Agrupamento grupo)) {
                throw new IllegalArgumentException(
                        "Linha %d: o item pai %s não é um grupo de etapas.".formatted(linha.numeroLinha(), numeroPai));
            }
            pai = grupo;
        }

        double ordem = posicao * INTERVALO_POSICAO;
        Cronograma componente;
        if (linha.isAgrupamento()) {
            componente = new AgrupamentoObra(obra, linha.descricao(), linha.item(), pai, ordem);
        } else {
            var item = new AtividadeObra(obra, linha.descricao(), linha.descricao(), pai, ordem, null, null);
            item.atualizarDadosOrcamento(
                    linha.descricao(),
                    linha.item(),
                    null,
                    linha.codigo(),
                    null,
                    null,
                    linha.unidade(),
                    linha.quantidade(),
                    null,
                    null,
                    null,
                    null);
            componente = item;
        }
        obra.adicionarCronograma(componente, pai);
        return componente;
    }

    /** "1.2.3" -> "1.2"; "1" -> null. */
    private static String numeroDoPai(String numero) {
        int ultimoPonto = numero.lastIndexOf('.');
        return ultimoPonto < 0 ? null : numero.substring(0, ultimoPonto);
    }
}
