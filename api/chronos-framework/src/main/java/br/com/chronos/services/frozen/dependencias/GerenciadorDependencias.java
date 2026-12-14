package br.com.chronos.services.frozen.dependencias;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.port.IDependenciaRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Frozen: valida precedências construtivas e filtra atividades independentes no grafo de dependências. */
public class GerenciadorDependencias {
    private final IDependenciaRepository dependenciaRepository;

    public GerenciadorDependencias(IDependenciaRepository dependenciaRepository) {
        this.dependenciaRepository = dependenciaRepository;
    }

    public List<String> validarPrecedencias(Atividade atividade) {
        Projeto projeto = atividade.getProjeto();
        if (projeto == null || projeto.getId() == null) {
            return List.of();
        }
        return dependenciaRepository.findByProjetoId(projeto.getId()).stream()
                .filter(d -> d.getSucessora().getId().equals(atividade.getId()))
                .filter(Dependencia::isObrigatoria)
                .filter(d -> !RegraLiberacao.estaSatisfeita(
                        d.getTipo(), d.getPredecessora().obterPercentualAtual()))
                .map(d -> d.getPredecessora().getCodigo() == null
                        ? d.getPredecessora().getDescricao()
                        : d.getPredecessora().getCodigo())
                .toList();
    }

    @SuppressWarnings("unchecked")
    public <A extends Atividade> List<A> buscarCandidatasIndependentes(A atrasada) {
        Projeto projeto = atrasada.getProjeto();
        if (projeto == null) {
            return List.of();
        }
        List<Dependencia> dependencias =
                projeto.getId() == null ? List.of() : dependenciaRepository.findByProjetoId(projeto.getId());

        UUID idAtrasada = atrasada.getId();
        GrafoDependencias grafo = new GrafoDependencias(dependencias.stream()
                .map(d -> new GrafoDependencias.Aresta(
                        d.getPredecessora().getId(), d.getSucessora().getId()))
                .toList());
        Set<UUID> dependentesDaAtrasada = grafo.buscarDescendentes(idAtrasada);
        Set<UUID> bloqueadas = dependencias.stream()
                .filter(Dependencia::isObrigatoria)
                .filter(d -> !RegraLiberacao.estaSatisfeita(
                        d.getTipo(), d.getPredecessora().obterPercentualAtual()))
                .map(d -> d.getSucessora().getId())
                .collect(Collectors.toSet());

        return projeto.listarAtividades().stream()
                .filter(r -> r != atrasada && !r.getId().equals(idAtrasada))
                .filter(r -> r.obterPercentualAtual().signum() == 0)
                .filter(r -> !dependentesDaAtrasada.contains(r.getId()))
                .filter(r -> !bloqueadas.contains(r.getId()))
                .map(r -> (A) r)
                .toList();
    }
}
