package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias.Aresta;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.RegraLiberacao;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput.EtapaResumo;
import jakarta.persistence.EntityNotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC06 — configura vínculos de precedência entre etapas, impedindo ciclos (deadlock) na EAP. */
@Service
public class DependenciaEtapaService {
    static final int DESFASAMENTO_MAXIMO_DIAS = 365;

    private final IObraRepository obraRepository;
    private final IDependenciaRepository repository;

    public DependenciaEtapaService(IObraRepository obraRepository, IDependenciaRepository repository) {
        this.obraRepository = obraRepository;
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<DependenciaOutput> listar(UUID obraId) {
        Map<UUID, AtividadeObra> etapas = etapasPorId(obterObra(obraId));
        return repository.findByProjetoId(obraId).stream()
                .sorted(Comparator.comparing((Dependencia d) -> posicao(etapas, d.getSucessora()))
                        .thenComparing(d -> posicao(etapas, d.getPredecessora())))
                .map(dependencia -> toOutput(dependencia, etapas))
                .toList();
    }

    @Transactional
    public DependenciaOutput criar(UUID obraId, DependenciaInput input) {
        ProjetoObra obra = obterObra(obraId);
        Map<UUID, AtividadeObra> etapas = etapasPorId(obra);
        AtividadeObra predecessora = obterEtapa(etapas, input.predecessoraId(), "predecessora");
        AtividadeObra sucessora = obterEtapa(etapas, input.sucessoraId(), "sucessora");
        if (predecessora == sucessora) {
            throw new IllegalArgumentException("Uma etapa não pode depender de si mesma.");
        }

        List<Dependencia> existentes = repository.findByProjetoId(obraId);
        boolean duplicada = existentes.stream()
                .anyMatch(d -> d.getPredecessora().getId().equals(predecessora.getId())
                        && d.getSucessora().getId().equals(sucessora.getId()));
        if (duplicada) {
            throw new ConflitoException(
                    "Já existe um vínculo em que %s depende de %s.".formatted(rotulo(sucessora), rotulo(predecessora)));
        }

        GrafoDependencias grafo = new GrafoDependencias(existentes.stream()
                .map(d ->
                        new Aresta(d.getPredecessora().getId(), d.getSucessora().getId()))
                .toList());

        grafo.detectarCicloAoAdicionar(predecessora.getId(), sucessora.getId()).ifPresent(ciclo -> {
            throw new ConflitoException(
                    "Vínculo recusado: criaria um ciclo na EAP (%s). Uma etapa não pode depender, direta ou indiretamente, de si mesma."
                            .formatted(ciclo.stream()
                                    .map(id -> rotulo(etapas.get(id)))
                                    .collect(Collectors.joining(" → "))));
        });

        Dependencia dependencia = new Dependencia(
                obra,
                predecessora,
                sucessora,
                input.tipo() == null ? TipoDependencia.FI : input.tipo(),
                desfasamento(input.desfasamentoDias()),
                input.obrigatoria() == null || input.obrigatoria());
        return toOutput(repository.save(dependencia), etapas);
    }

    @Transactional
    public DependenciaOutput atualizar(UUID obraId, UUID dependenciaId, DependenciaInput input) {
        Map<UUID, AtividadeObra> etapas = etapasPorId(obterObra(obraId));
        Dependencia dependencia = obterDependencia(obraId, dependenciaId);
        dependencia.atualizar(
                input.tipo() == null ? dependencia.getTipo() : input.tipo(),
                input.desfasamentoDias() == null
                        ? dependencia.getDesfasamentoDias()
                        : desfasamento(input.desfasamentoDias()),
                input.obrigatoria() == null ? dependencia.isObrigatoria() : input.obrigatoria());
        return toOutput(dependencia, etapas);
    }

    @Transactional
    public void remover(UUID obraId, UUID dependenciaId) {
        repository.delete(obterDependencia(obraId, dependenciaId));
    }

    private Dependencia obterDependencia(UUID obraId, UUID dependenciaId) {
        return repository
                .findById(dependenciaId)
                .filter(d -> d.getProjeto().getId().equals(obraId))
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dependência com ID %s não foi encontrada na obra".formatted(dependenciaId)));
    }

    private static int desfasamento(Integer dias) {
        if (dias == null) {
            return 0;
        }
        if (Math.abs(dias) > DESFASAMENTO_MAXIMO_DIAS) {
            throw new IllegalArgumentException("O desfasamento deve estar entre -%d e %d dias."
                    .formatted(DESFASAMENTO_MAXIMO_DIAS, DESFASAMENTO_MAXIMO_DIAS));
        }
        return dias;
    }

    private ProjetoObra obterObra(UUID id) {
        return obraRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id)));
    }

    private static Map<UUID, AtividadeObra> etapasPorId(ProjetoObra obra) {
        return obra.getItensSinapi().stream().collect(Collectors.toMap(AtividadeObra::getId, Function.identity()));
    }

    private static AtividadeObra obterEtapa(Map<UUID, AtividadeObra> etapas, UUID id, String papel) {
        if (id == null) {
            throw new IllegalArgumentException("Informe a etapa %s.".formatted(papel));
        }
        AtividadeObra item = etapas.get(id);
        if (item == null) {
            throw new EntityNotFoundException("Etapa %s com ID %s não foi encontrada na obra".formatted(papel, id));
        }
        return item;
    }

    private static double posicao(Map<UUID, AtividadeObra> etapas, Atividade etapa) {
        AtividadeObra item = etapas.get(etapa.getId());
        return item == null ? Double.MAX_VALUE : item.getPosicao();
    }

    private static String rotulo(AtividadeObra item) {
        return item.getCodigo() == null ? item.getNome() : item.getCodigo();
    }

    private static DependenciaOutput toOutput(Dependencia dependencia, Map<UUID, AtividadeObra> etapas) {
        return new DependenciaOutput(
                dependencia.getId(),
                resumo(etapas.get(dependencia.getPredecessora().getId()), dependencia.getPredecessora()),
                resumo(etapas.get(dependencia.getSucessora().getId()), dependencia.getSucessora()),
                dependencia.getTipo(),
                dependencia.getDesfasamentoDias(),
                dependencia.isObrigatoria(),
                RegraLiberacao.estaSatisfeita(
                        dependencia.getTipo(), dependencia.getPredecessora().obterPercentualAtual()),
                dependencia.getCriadaEm());
    }

    private static EtapaResumo resumo(AtividadeObra item, Atividade etapa) {
        return item == null
                ? new EtapaResumo(etapa.getId(), null, etapa.getDescricao())
                : new EtapaResumo(etapa.getId(), item.getCodigo(), item.getNome());
    }
}
