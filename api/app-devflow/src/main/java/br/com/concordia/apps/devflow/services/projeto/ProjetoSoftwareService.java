package br.com.concordia.apps.devflow.services.projeto;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.hot.importacao.ImportadorBacklogJson;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.medicao.GerenciadorMedicoesDevFlow;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.VerificadorAtrasosDevFlow;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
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

/**
 * Porta única do DevFlow para o controller: cadastro do backlog, consultas e dependências, e a delegação aos templates
 * do ChronosFramework (apontamento de horas e reprogramação de sprint).
 */
@Service
@Transactional(readOnly = true)
public class ProjetoSoftwareService {

    private final IProjetoSoftwareRepository repository;
    private final GerenciadorCronograma<ProjetoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput>
            cronograma;
    private final IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso;
    private final GerenciadorDependencias etapas;
    private final GerenciadorMedicoesDevFlow gerenciadorMedicoes;
    private final VerificadorAtrasosDevFlow verificadorAtrasos;

    public ProjetoSoftwareService(
            IProjetoSoftwareRepository repository,
            GerenciadorCronograma<ProjetoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput> cronograma,
            IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso,
            GerenciadorDependencias etapas,
            GerenciadorMedicoesDevFlow gerenciadorMedicoes,
            VerificadorAtrasosDevFlow verificadorAtrasos) {
        this.repository = repository;
        this.cronograma = cronograma;
        this.regraProgresso = regraProgresso;
        this.etapas = etapas;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
    }

    // ======= vvv hot spots vvv =======

    /**
     * Importa um backlog: o ImportadorBacklogJson (hot spot) lê o arquivo e o GerenciadorCronograma grava o projeto e
     * cadastra os vínculos pela regra do cadastro manual. Um ciclo no arquivo desfaz a transação inteira.
     */
    @Transactional
    public ImportacaoBacklogOutput importarBacklog(BacklogImportado backlog) {
        ImportadorBacklogJson importador = new ImportadorBacklogJson(backlog);
        ProjetoDevFlow salvo = cronograma.importar(importador);
        return new ImportacaoBacklogOutput(
                salvo.getId(),
                salvo.getDescricao(),
                importador.getQuantidadeEpicos(),
                importador.getQuantidadeItens(),
                importador.getVinculos().size());
    }

    /**
     * Aponta horas no item pelo template do framework e devolve o item já atualizado. A transação do template (REQUIRED)
     * participa desta, então a leitura final vê o estado em memória da mesma sessão.
     */
    @Transactional
    public UserStoryOutput apontarHoras(UUID projetoId, UUID itemId, MedicaoInput input) {
        gerenciadorMedicoes.registrarMedicao(projetoId, itemId, input);
        return buscarItemPorId(projetoId, itemId);
    }

    @Transactional
    public PlanoReprogramacao analisarAtraso(UUID projetoId, AtrasoSprintInput input) {
        return verificadorAtrasos.analisarAtraso(projetoId, input);
    }

    /** Puxa o item adiantado para logo após o atrasado e devolve o backlog na nova ordem. */
    @Transactional
    public List<UserStoryOutput> aplicarAdiantamento(UUID projetoId, UUID itemAtrasadoId, UUID itemAdiantadoId) {
        verificadorAtrasos.aplicarAdiantamento(projetoId, itemAtrasadoId, itemAdiantadoId);
        return listarItens(projetoId);
    }

    // ======= ^^^ hot spots ^^^ =======

    // ======= vvv frozen spots vvv ======

    @Transactional
    public ProjetoSoftwareOutput criar(ProjetoSoftwareInput input) {
        return toOutput(cronograma.criarProjeto(input));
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
        Dependencia dependencia = cronograma.cadastrarDependencia(
                projeto, predecessora, sucessora, input.tipo(), null, input.obrigatoria());
        return toOutput(dependencia);
    }

    public List<DependenciaBacklogOutput> listarDependencias(UUID projetoId) {
        obter(projetoId);
        return cronograma.listarDependencias(projetoId).stream()
                .map(this::toOutput)
                .toList();
    }

    // ======= ^^^ frozen spots ^^^ ======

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
