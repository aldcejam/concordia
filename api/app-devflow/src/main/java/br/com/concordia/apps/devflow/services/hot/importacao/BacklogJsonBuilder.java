package br.com.concordia.apps.devflow.services.hot.importacao;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.entities.valueobjects.GrafoDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.importacao.ICronogramaBuilder;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.EpicoImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.ItemImportado;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * ConcreteBuilder: monta um ProjetoDevFlow a partir do backlog em JSON. Diferente dos builders do Concordia, usa o
 * passo {@code buildGrafoDependencias} do Director: as dependências entre itens já vêm no próprio backlog.
 */
public class BacklogJsonBuilder implements ICronogramaBuilder {

    private static final double INTERVALO_POSICAO = 1000.0;

    private final BacklogImportado backlog;
    private final Map<String, AtividadeDevFlow> itensPorChave = new LinkedHashMap<>();
    private final List<Dependencia> dependencias = new ArrayList<>();
    private ProjetoDevFlow projeto;
    private int epicos;

    public BacklogJsonBuilder(BacklogImportado backlog) {
        this.backlog = backlog;
    }

    @Override
    public void buildCabecalhoProjeto() {
        if (backlog == null || backlog.nome() == null || backlog.nome().isBlank()) {
            throw new IllegalArgumentException("Informe o nome do projeto no backlog.");
        }
        if (backlog.velocityPontos() == null) {
            throw new IllegalArgumentException("Informe a velocity da sprint (velocityPontos) no backlog.");
        }
        projeto = new ProjetoDevFlow(backlog.nome().trim(), backlog.velocityPontos(), backlog.repositorio());
    }

    @Override
    public void buildArvoreCronogramas() {
        if (projeto == null) {
            throw new IllegalStateException("O cabeçalho do projeto deve ser construído antes da árvore.");
        }
        Set<String> chaves = new HashSet<>();
        int posicao = 0;
        for (EpicoImportado e : backlog.epicos() == null ? List.<EpicoImportado>of() : backlog.epicos()) {
            exigirChaveNova(chaves, e.chave());
            AgrupamentoDevFlow epico = new AgrupamentoDevFlow(
                    projeto, e.nome(), e.chave(), null, ++posicao * INTERVALO_POSICAO, e.objetivo());
            projeto.adicionarCronograma(epico, null);
            epicos++;
            for (ItemImportado i : e.itens() == null ? List.<ItemImportado>of() : e.itens()) {
                exigirChaveNova(chaves, i.chave());
                AtividadeDevFlow item = new AtividadeDevFlow(
                        projeto,
                        i.chave(),
                        i.titulo(),
                        i.descricao(),
                        epico,
                        ++posicao * INTERVALO_POSICAO,
                        null,
                        null,
                        i.tipo() == null ? TipoItemBacklog.HISTORIA : i.tipo(),
                        i.storyPoints(),
                        i.valorNegocio() == null ? 0 : i.valorNegocio(),
                        i.squad(),
                        i.branch(),
                        i.horasEstimadas(),
                        i.criteriosAceite() == null ? null : String.join("\n", i.criteriosAceite()));
                projeto.adicionarCronograma(item, epico);
                itensPorChave.put(i.chave(), item);
            }
        }
    }

    /** As dependências do JSON viram Dependencia (Fim → Início, obrigatória), recusando chaves e ciclos inválidos. */
    @Override
    public void buildGrafoDependencias() {
        List<GrafoDependencias.Aresta> arestas = new ArrayList<>();
        for (EpicoImportado e : backlog.epicos() == null ? List.<EpicoImportado>of() : backlog.epicos()) {
            for (ItemImportado i : e.itens() == null ? List.<ItemImportado>of() : e.itens()) {
                for (String chavePredecessora : i.dependeDe() == null ? List.<String>of() : i.dependeDe()) {
                    AtividadeDevFlow predecessora = itensPorChave.get(chavePredecessora);
                    if (predecessora == null) {
                        throw new IllegalArgumentException(
                                "%s depende de %s, que não existe no backlog.".formatted(i.chave(), chavePredecessora));
                    }
                    AtividadeDevFlow sucessora = itensPorChave.get(i.chave());
                    Optional<List<UUID>> ciclo = new GrafoDependencias(arestas)
                            .detectarCicloAoAdicionar(idSintetico(chavePredecessora), idSintetico(i.chave()));
                    if (ciclo.isPresent()) {
                        throw new IllegalArgumentException(
                                "As dependências do backlog formam um ciclo envolvendo %s.".formatted(i.chave()));
                    }
                    arestas.add(new GrafoDependencias.Aresta(idSintetico(chavePredecessora), idSintetico(i.chave())));
                    dependencias.add(new Dependencia(projeto, predecessora, sucessora, TipoDependencia.FI, 0, true));
                }
            }
        }
    }

    @Override
    public Projeto getProjetoEstruturado() {
        return projeto;
    }

    /** Dependências montadas; o serviço as grava depois que o projeto recebe ids. */
    public List<Dependencia> getDependencias() {
        return List.copyOf(dependencias);
    }

    public int getQuantidadeEpicos() {
        return epicos;
    }

    public int getQuantidadeItens() {
        return itensPorChave.size();
    }

    public String chavesImportadas() {
        return itensPorChave.keySet().stream().collect(Collectors.joining(", "));
    }

    private static void exigirChaveNova(Set<String> chaves, String chave) {
        if (chave == null || chave.isBlank()) {
            throw new IllegalArgumentException("Todo épico e item do backlog precisa de uma chave.");
        }
        if (!chaves.add(chave)) {
            throw new IllegalArgumentException("A chave %s aparece mais de uma vez no backlog.".formatted(chave));
        }
    }

    /** Os itens ainda não têm id antes de salvar; o grafo usa um id derivado da chave só para detectar ciclos. */
    private static UUID idSintetico(String chave) {
        return UUID.nameUUIDFromBytes(chave.getBytes(StandardCharsets.UTF_8));
    }
}
