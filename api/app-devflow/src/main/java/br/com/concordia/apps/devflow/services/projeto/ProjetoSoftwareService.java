package br.com.concordia.apps.devflow.services.projeto;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias;
import br.com.chronos.exceptions.ConflitoException;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.hot.importacao.BacklogJsonBuilder;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ImportacaoBacklogOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryOutput;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso do DevFlow que não são fluxos frozen: cadastro do backlog, consultas e dependências. */
@Service
@Transactional(readOnly = true)
public class ProjetoSoftwareService {

    private final IProjetoSoftwareRepository repository;
    private final GerenciadorCronograma<ProjetoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput>
            cronograma;
    private final IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso;
    private final GerenciadorDependencias etapas;
    private final IDependenciaRepository dependenciaRepository;
    private final ImportadorCronogramaDirector director;

    public ProjetoSoftwareService(
            IProjetoSoftwareRepository repository,
            GerenciadorCronograma<ProjetoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput> cronograma,
            IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso,
            GerenciadorDependencias etapas,
            IDependenciaRepository dependenciaRepository,
            ImportadorCronogramaDirector director) {
        this.repository = repository;
        this.director = director;
        this.cronograma = cronograma;
        this.regraProgresso = regraProgresso;
        this.etapas = etapas;
        this.dependenciaRepository = dependenciaRepository;
    }

    @Transactional
    public ProjetoSoftwareOutput criar(ProjetoSoftwareInput input) {
        return toOutput(cronograma.criarProjeto(input));
    }

    /** Importa um backlog: o Director conduz o BacklogJsonBuilder e as dependências são gravadas após o projeto. */
    @Transactional
    public ImportacaoBacklogOutput importarBacklog(BacklogImportado backlog) {
        BacklogJsonBuilder builder = new BacklogJsonBuilder(backlog);
        ProjetoDevFlow projeto = (ProjetoDevFlow) director.construirCronograma(builder);
        ProjetoDevFlow salvo = repository.save(projeto);
        builder.getDependencias().forEach(dependenciaRepository::save);
        return new ImportacaoBacklogOutput(
                salvo.getId(),
                salvo.getDescricao(),
                builder.getQuantidadeEpicos(),
                builder.getQuantidadeItens(),
                builder.getDependencias().size());
    }

    public List<ProjetoSoftwareOutput> listar() {
        return repository.findAll().stream().map(this::toOutput).toList();
    }

    public ProjetoSoftwareOutput buscarPorId(UUID id) {
        return toOutput(obter(id));
    }

    @Transactional
    public EpicoOutput criarEpico(UUID projetoId, EpicoInput input) {
        AgrupamentoDevFlow epico = (AgrupamentoDevFlow)
                cronograma.criarGrupo(projetoId, input.nome(), input.chave(), null, input.posicao());
        epico.definirObjetivo(input.objetivo());
        return toOutput(epico);
    }

    public List<EpicoOutput> listarEpicos(UUID projetoId) {
        return obter(projetoId).getCronogramas().stream()
                .filter(AgrupamentoDevFlow.class::isInstance)
                .map(AgrupamentoDevFlow.class::cast)
                .map(this::toOutput)
                .toList();
    }

    @Transactional
    public UserStoryOutput criarItem(UUID projetoId, UserStoryInput input) {
        AtividadeDevFlow item = cronograma.adicionarAtividade(projetoId, input, input.idEpico());
        return toOutput(item, (ProjetoDevFlow) item.getProjeto());
    }

    public List<UserStoryOutput> listarItens(UUID projetoId) {
        ProjetoDevFlow projeto = obter(projetoId);
        return projeto.getItensBacklog().stream().map(i -> toOutput(i, projeto)).toList();
    }

    public UserStoryOutput buscarItemPorId(UUID projetoId, UUID itemId) {
        ProjetoDevFlow projeto = obter(projetoId);
        return toOutput(obterItem(projeto, itemId), projeto);
    }

    @Transactional
    public UserStoryOutput atualizarCriterios(UUID projetoId, UUID itemId, boolean atendidos) {
        ProjetoDevFlow projeto = obter(projetoId);
        AtividadeDevFlow item = obterItem(projeto, itemId);
        item.marcarCriterios(atendidos);
        repository.save(projeto);
        return toOutput(item, projeto);
    }

    @Transactional
    public DependenciaBacklogOutput criarDependencia(UUID projetoId, DependenciaBacklogInput input) {
        ProjetoDevFlow projeto = obter(projetoId);
        AtividadeDevFlow predecessora = obterItem(projeto, input.idPredecessora());
        AtividadeDevFlow sucessora = obterItem(projeto, input.idSucessora());
        List<Dependencia> existentes = dependenciaRepository.findByProjetoId(projetoId);
        boolean duplicada = existentes.stream()
                .anyMatch(d -> d.getPredecessora().getId().equals(predecessora.getId())
                        && d.getSucessora().getId().equals(sucessora.getId()));
        if (duplicada) {
            throw new ConflitoException(
                    "%s já depende de %s.".formatted(sucessora.getCodigo(), predecessora.getCodigo()));
        }
        GrafoDependencias grafo = new GrafoDependencias(existentes.stream()
                .map(d -> new GrafoDependencias.Aresta(
                        d.getPredecessora().getId(), d.getSucessora().getId()))
                .toList());
        grafo.detectarCicloAoAdicionar(predecessora.getId(), sucessora.getId()).ifPresent(ciclo -> {
            throw new ConflitoException("Dependência recusada: %s → %s fecharia um ciclo no backlog."
                    .formatted(predecessora.getCodigo(), sucessora.getCodigo()));
        });
        Dependencia dependencia = cronograma.cadastrarDependencia(
                projeto,
                predecessora,
                sucessora,
                input.tipo() == null ? TipoDependencia.FI : input.tipo(),
                0,
                input.obrigatoria() == null || input.obrigatoria());
        return toOutput(dependencia);
    }

    public List<DependenciaBacklogOutput> listarDependencias(UUID projetoId) {
        obter(projetoId);
        return dependenciaRepository.findByProjetoId(projetoId).stream()
                .map(this::toOutput)
                .toList();
    }

    private ProjetoDevFlow obter(UUID id) {
        return repository
                .findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Projeto de software com ID %s não foi encontrado".formatted(id)));
    }

    private static AtividadeDevFlow obterItem(ProjetoDevFlow projeto, UUID itemId) {
        return projeto.getItensBacklog().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() ->
                        new EntityNotFoundException("Item com ID %s não foi encontrado no projeto".formatted(itemId)));
    }

    private ProjetoSoftwareOutput toOutput(ProjetoDevFlow p) {
        return new ProjetoSoftwareOutput(
                p.getId(),
                p.getDescricao(),
                p.getStatus(),
                p.getVelocityPontos(),
                p.getRepositorio(),
                p.totalStoryPoints(),
                p.calcularProgressoGlobal(regraProgresso));
    }

    private EpicoOutput toOutput(AgrupamentoDevFlow e) {
        return new EpicoOutput(e.getId(), e.getCodigo(), e.getNome(), e.getObjetivo(), e.getProgressoConsolidado());
    }

    private UserStoryOutput toOutput(AtividadeDevFlow i, ProjetoDevFlow projeto) {
        return new UserStoryOutput(
                i.getId(),
                i.getCodigo(),
                i.getNome(),
                i.getTipo(),
                i.getPai() == null ? null : i.getPai().getId(),
                i.getStoryPoints(),
                i.getValorNegocio(),
                i.getSquad(),
                i.getBranch(),
                i.getHorasEstimadas(),
                i.horasConsumidas(),
                i.isCriteriosAtendidos(),
                i.obterPercentualAtual(),
                regraProgresso.calcularPeso(i, projeto),
                etapas.validarPrecedencias(i));
    }

    private DependenciaBacklogOutput toOutput(Dependencia d) {
        return new DependenciaBacklogOutput(
                d.getId(),
                d.getPredecessora().getId(),
                d.getPredecessora().getCodigo(),
                d.getSucessora().getId(),
                d.getSucessora().getCodigo(),
                d.getTipo(),
                d.isObrigatoria());
    }
}
