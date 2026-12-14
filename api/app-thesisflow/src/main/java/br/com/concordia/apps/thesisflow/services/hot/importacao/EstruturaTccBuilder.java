package br.com.concordia.apps.thesisflow.services.hot.importacao;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.importacao.ICronogramaBuilder;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.BlocoTccImportado;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.SecaoTccImportada;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public abstract class EstruturaTccBuilder implements ICronogramaBuilder {

    private static final double INTERVALO_POSICAO = 1000.0;

    private final Map<String, AtividadeThesisFlow> secoesPorCodigo = new LinkedHashMap<>();
    private final List<Dependencia> dependencias = new ArrayList<>();
    private EstruturaTccImportada estrutura;
    private ProjetoThesisFlow projeto;
    private int blocos;

    protected abstract EstruturaTccImportada lerEstrutura();

    @Override
    public void buildCabecalhoProjeto() {
        estrutura = lerEstrutura();
        if (estrutura == null
                || estrutura.titulo() == null
                || estrutura.titulo().isBlank()) {
            throw new IllegalArgumentException("Informe o título do trabalho.");
        }
        if (estrutura.orientador() == null || estrutura.orientador().isBlank()) {
            throw new IllegalArgumentException("Informe o orientador do trabalho.");
        }
        projeto = new ProjetoThesisFlow(
                estrutura.titulo().trim(),
                textoOuNulo(estrutura.autor()),
                estrutura.orientador().trim(),
                textoOuNulo(estrutura.programa()));
    }

    @Override
    public void buildArvoreCronogramas() {
        if (projeto == null) {
            throw new IllegalStateException("O cabeçalho do projeto deve ser construído antes da árvore.");
        }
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

    @Override
    public void buildGrafoDependencias() {
        List<GrafoDependencias.Aresta> arestas = new ArrayList<>();
        for (BlocoTccImportado b : listaOuVazia(estrutura.blocos())) {
            for (SecaoTccImportada s : listaOuVazia(b.secoes())) {
                for (String codigoPredecessora : listaOuVazia(s.dependeDe())) {
                    AtividadeThesisFlow predecessora = secoesPorCodigo.get(codigoPredecessora);
                    if (predecessora == null) {
                        throw new IllegalArgumentException("%s depende de %s, que não existe na estrutura."
                                .formatted(s.codigo(), codigoPredecessora));
                    }
                    Optional<List<UUID>> ciclo = new GrafoDependencias(arestas)
                            .detectarCicloAoAdicionar(idSintetico(codigoPredecessora), idSintetico(s.codigo()));
                    if (ciclo.isPresent()) {
                        throw new IllegalArgumentException(
                                "As dependências da estrutura formam um ciclo envolvendo %s.".formatted(s.codigo()));
                    }
                    arestas.add(new GrafoDependencias.Aresta(idSintetico(codigoPredecessora), idSintetico(s.codigo())));
                    dependencias.add(new Dependencia(
                            projeto, predecessora, secoesPorCodigo.get(s.codigo()), TipoDependencia.FI, 0, true));
                }
            }
        }
    }

    @Override
    public Projeto getProjetoEstruturado() {
        return projeto;
    }

    public List<Dependencia> getDependencias() {
        return List.copyOf(dependencias);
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

    private static UUID idSintetico(String codigo) {
        return UUID.nameUUIDFromBytes(codigo.getBytes(StandardCharsets.UTF_8));
    }
}
