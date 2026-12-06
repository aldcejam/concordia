package br.com.concordia.apps.concordia.services.hot.importacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ErroImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.LinhaImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.NoEapResumo;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ConcreteBuilder: cria uma ProjetoObra a partir da EAP em CSV (numeração "1", "1.1", "1.1.1"), com Agrupamento nas
 * linhas sem código e AtividadeObra nas linhas com código. O CSV não traz valores: pesos e totais ficam zerados.
 */
public class EapCsvBuilder extends ImportacaoObraBuilder {
    public static final String FORMATO = "EAP em CSV";

    private final List<LinhaImportacao> linhas;

    public EapCsvBuilder(List<LinhaImportacao> linhas, DadosObraImportacao dados, Empresa empresa) {
        super(dados, empresa);
        this.linhas = linhas;
    }

    @Override
    protected void montarArvore() {
        Map<String, Agrupamento> grupos = new HashMap<>();
        Map<String, String> caminhos = new HashMap<>();
        for (LinhaImportacao linha : linhas) {
            String numeroPai = numeroDoPai(linha.item());
            Agrupamento pai = grupos.get(numeroPai);
            String caminhoPai = caminhos.get(numeroPai);
            if (linha.isAgrupamento()) {
                grupos.put(linha.item(), adicionarGrupo(linha.descricao(), linha.item(), pai));
                caminhos.put(
                        linha.item(),
                        caminhoPai == null ? linha.descricao() : caminhoPai + SEPARADOR_MACROETAPA + linha.descricao());
            } else {
                AtividadeObra etapa = adicionarEtapa(linha.descricao(), pai);
                etapa.atualizarDadosOrcamento(
                        linha.descricao(),
                        linha.item(),
                        null,
                        linha.codigo(),
                        null,
                        caminhoPai,
                        linha.unidade(),
                        linha.quantidade(),
                        null,
                        null,
                        null,
                        null);
            }
        }
    }

    /** Monta a árvore do resumo e acumula os erros de estrutura (item duplicado, pai ausente ou que não é grupo). */
    @Override
    protected ResumoImportacao montarResumo() {
        List<ErroImportacao> erros = new ArrayList<>();
        Map<String, Linha> porNumero = new HashMap<>();
        List<Linha> raizes = new ArrayList<>();
        int itens = 0;
        int grupos = 0;
        int gruposRaiz = 0;

        if (linhas.isEmpty()) {
            erros.add(ErroImportacao.geral("Nenhuma linha da EAP foi encontrada no arquivo."));
        }
        for (LinhaImportacao linha : linhas) {
            if (porNumero.containsKey(linha.item())) {
                erros.add(ErroImportacao.naLinha(
                        linha.numeroLinha(), "item", "Item %s está duplicado.".formatted(linha.item())));
                continue;
            }
            EapCsvBuilder.Linha no = new Linha(linha);
            String numeroPai = numeroDoPai(linha.item());
            if (numeroPai == null) {
                raizes.add(no);
            } else {
                EapCsvBuilder.Linha pai = porNumero.get(numeroPai);
                if (pai == null) {
                    erros.add(ErroImportacao.naLinha(
                            linha.numeroLinha(),
                            "item",
                            "Item pai %s do item %s não foi encontrado antes dele."
                                    .formatted(numeroPai, linha.item())));
                    continue;
                }
                if (!pai.linha.isAgrupamento()) {
                    erros.add(ErroImportacao.naLinha(
                            linha.numeroLinha(),
                            "item",
                            "O item pai %s não é um grupo de etapas.".formatted(numeroPai)));
                    continue;
                }
                pai.filhos.add(no);
            }
            porNumero.put(linha.item(), no);
            if (linha.isAgrupamento()) {
                grupos++;
                if (numeroPai == null) {
                    gruposRaiz++;
                }
            } else {
                itens++;
            }
        }

        List<NoEapResumo> eap = raizes.stream().map(Linha::paraResumo).toList();
        return new ResumoImportacao(
                FORMATO,
                null,
                null,
                itens,
                gruposRaiz,
                grupos - gruposRaiz,
                0,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                eap,
                List.copyOf(erros),
                List.of("O CSV não traz valores: totais e pesos financeiros ficam zerados."));
    }

    /** "1.2.3" -> "1.2"; "1" -> null. */
    private static String numeroDoPai(String numero) {
        int ultimoPonto = numero.lastIndexOf('.');
        return ultimoPonto < 0 ? null : numero.substring(0, ultimoPonto);
    }

    private static final class Linha {
        private final LinhaImportacao linha;
        private final List<Linha> filhos = new ArrayList<>();

        private Linha(LinhaImportacao linha) {
            this.linha = linha;
        }

        int contarItens() {
            return linha.isAgrupamento()
                    ? filhos.stream().mapToInt(Linha::contarItens).sum()
                    : 1;
        }

        NoEapResumo paraResumo() {
            return new NoEapResumo(
                    linha.item(),
                    linha.descricao(),
                    !linha.isAgrupamento(),
                    null,
                    linha.codigo(),
                    linha.unidade(),
                    linha.quantidade(),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    contarItens(),
                    filhos.stream().map(Linha::paraResumo).toList());
        }
    }
}
