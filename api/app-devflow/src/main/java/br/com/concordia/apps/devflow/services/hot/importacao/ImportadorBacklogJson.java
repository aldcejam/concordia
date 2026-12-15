package br.com.concordia.apps.devflow.services.hot.importacao;

import br.com.chronos.services.hot.importacao.ImportadorCronograma;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.EpicoImportado;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.ItemImportado;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Importa um backlog JSON: projeto, épicos com seus itens e as dependências entre itens (Template Method). */
public class ImportadorBacklogJson extends ImportadorCronograma<ProjetoDevFlow> {

    private static final double INTERVALO_POSICAO = 1000.0;

    private final BacklogImportado backlog;
    private final Map<String, AtividadeDevFlow> itensPorChave = new LinkedHashMap<>();
    private int epicos;

    public ImportadorBacklogJson(BacklogImportado backlog) {
        this.backlog = backlog;
    }

    @Override
    protected ProjetoDevFlow criarProjeto() {
        if (backlog == null || backlog.nome() == null || backlog.nome().isBlank()) {
            throw new IllegalArgumentException("Informe o nome do projeto no backlog.");
        }
        if (backlog.velocityPontos() == null) {
            throw new IllegalArgumentException("Informe a velocity da sprint (velocityPontos) no backlog.");
        }
        return new ProjetoDevFlow(backlog.nome().trim(), backlog.velocityPontos(), backlog.repositorio());
    }

    @Override
    protected void montarArvore(ProjetoDevFlow projeto) {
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

    /**
     * Resolve as chaves de "dependeDe" e declara cada vínculo (Fim → Início, obrigatório); chave inexistente é erro de
     * leitura do arquivo. Duplicata e ciclo são recusados pelo GerenciadorCronograma ao gravar.
     */
    @Override
    protected void montarDependencias(ProjetoDevFlow projeto) {
        for (EpicoImportado e : backlog.epicos() == null ? List.<EpicoImportado>of() : backlog.epicos()) {
            for (ItemImportado i : e.itens() == null ? List.<ItemImportado>of() : e.itens()) {
                for (String chavePredecessora : i.dependeDe() == null ? List.<String>of() : i.dependeDe()) {
                    AtividadeDevFlow predecessora = itensPorChave.get(chavePredecessora);
                    if (predecessora == null) {
                        throw new IllegalArgumentException(
                                "%s depende de %s, que não existe no backlog.".formatted(i.chave(), chavePredecessora));
                    }
                    vincular(predecessora, itensPorChave.get(i.chave()));
                }
            }
        }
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
}
