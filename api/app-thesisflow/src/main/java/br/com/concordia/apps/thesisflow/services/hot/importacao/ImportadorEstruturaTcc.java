package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.chronos.services.hot.importacao.ImportadorCronograma;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.BlocoTccImportado;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.SecaoTccImportada;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Importa a estrutura de um TCC (blocos, seções e dependências). As subclasses só dizem de onde a estrutura
 * vem, em {@link #lerEstrutura()}; os passos da importação seguem o Template Method do framework.
 */
public abstract class ImportadorEstruturaTcc extends ImportadorCronograma<ProjetoThesisFlow> {

    private static final double INTERVALO_POSICAO = 1000.0;

    private final Map<String, AtividadeThesisFlow> secoesPorCodigo = new LinkedHashMap<>();
    private EstruturaTccImportada estrutura;
    private int blocos;

    protected abstract EstruturaTccImportada lerEstrutura();

    @Override
    protected ProjetoThesisFlow criarProjeto() {
        estrutura = lerEstrutura();
        if (estrutura == null
                || estrutura.titulo() == null
                || estrutura.titulo().isBlank()) {
            throw new IllegalArgumentException("Informe o título do trabalho.");
        }
        if (estrutura.orientador() == null || estrutura.orientador().isBlank()) {
            throw new IllegalArgumentException("Informe o orientador do trabalho.");
        }
        return new ProjetoThesisFlow(
                estrutura.titulo().trim(),
                textoOuNulo(estrutura.autor()),
                estrutura.orientador().trim(),
                textoOuNulo(estrutura.programa()));
    }

    @Override
    protected void montarArvore(ProjetoThesisFlow projeto) {
        Set<String> codigos = new HashSet<>();
        int posicao = 0;
        for (BlocoTccImportado b : listaOuVazia(estrutura.blocos())) {
            exigirCodigoNovo(codigos, b.codigo());
            if (b.nome() == null || b.nome().isBlank()) {
                throw new IllegalArgumentException("O bloco %s precisa de um nome.".formatted(b.codigo()));
            }
            AgrupamentoThesisFlow bloco = new AgrupamentoThesisFlow(
                    projeto, b.nome().trim(), b.codigo(), null, ++posicao * INTERVALO_POSICAO, textoOuNulo(b.ementa()));
            projeto.adicionarCronograma(bloco, null);
            blocos++;
            for (SecaoTccImportada s : listaOuVazia(b.secoes())) {
                exigirCodigoNovo(codigos, s.codigo());
                if (s.titulo() == null || s.titulo().isBlank()) {
                    throw new IllegalArgumentException("A seção %s precisa de um título.".formatted(s.codigo()));
                }
                if (s.meta() == null) {
                    throw new IllegalArgumentException("Informe a meta da seção %s.".formatted(s.codigo()));
                }
                AtividadeThesisFlow secao = new AtividadeThesisFlow(
                        projeto,
                        s.codigo(),
                        s.titulo().trim(),
                        s.descricao(),
                        bloco,
                        ++posicao * INTERVALO_POSICAO,
                        null,
                        null,
                        s.tipo() == null ? TipoSecaoPesquisa.TEXTUAL : s.tipo(),
                        s.natureza(),
                        s.meta(),
                        s.unidade(),
                        s.peso(),
                        s.comite(),
                        s.cluster());
                projeto.adicionarCronograma(secao, bloco);
                secoesPorCodigo.put(s.codigo(), secao);
            }
        }
        if (secoesPorCodigo.isEmpty()) {
            throw new IllegalArgumentException("A estrutura do trabalho não tem nenhuma seção.");
        }
    }

    /**
     * Resolve os códigos de "dependeDe" e declara cada vínculo (Fim → Início, obrigatório); código inexistente é erro
     * de leitura da estrutura. Duplicata e ciclo são recusados pelo GerenciadorCronograma ao gravar.
     */
    @Override
    protected void montarDependencias(ProjetoThesisFlow projeto) {
        for (BlocoTccImportado b : listaOuVazia(estrutura.blocos())) {
            for (SecaoTccImportada s : listaOuVazia(b.secoes())) {
                for (String codigoPredecessora : listaOuVazia(s.dependeDe())) {
                    AtividadeThesisFlow predecessora = secoesPorCodigo.get(codigoPredecessora);
                    if (predecessora == null) {
                        throw new IllegalArgumentException("%s depende de %s, que não existe na estrutura."
                                .formatted(s.codigo(), codigoPredecessora));
                    }
                    vincular(predecessora, secoesPorCodigo.get(s.codigo()));
                }
            }
        }
    }

    public int getQuantidadeBlocos() {
        return blocos;
    }

    public int getQuantidadeSecoes() {
        return secoesPorCodigo.size();
    }

    private static void exigirCodigoNovo(Set<String> codigos, String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Todo bloco e toda seção do trabalho precisam de um código.");
        }
        if (!codigos.add(codigo)) {
            throw new IllegalArgumentException("O código %s aparece mais de uma vez na estrutura.".formatted(codigo));
        }
    }

    private static <T> List<T> listaOuVazia(List<T> lista) {
        return lista == null ? List.of() : lista;
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
