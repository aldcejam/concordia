package br.com.concordia.apps.thesisflow.services.projeto;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorEstruturaTcc;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorEstruturaTccJson;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorSumarioMarkdown;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.medicao.GerenciadorMedicoesThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.VerificadorAtrasosThesisFlow;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.AtrasoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ImportacaoTccOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaOutput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProjetoPesquisaService {

    private final IProjetoPesquisaRepository repository;
    private final GerenciadorCronograma<
                    ProjetoThesisFlow, AtividadeThesisFlow, ProjetoPesquisaInput, CapituloPesquisaInput>
            cronograma;
    private final IRegraCalculoProgresso<AtividadeThesisFlow> regraProgresso;
    private final GerenciadorDependencias etapas;
    private final GerenciadorMedicoesThesisFlow gerenciadorMedicoes;
    private final VerificadorAtrasosThesisFlow verificadorAtrasos;

    public ProjetoPesquisaService(
            IProjetoPesquisaRepository repository,
            GerenciadorCronograma<ProjetoThesisFlow, AtividadeThesisFlow, ProjetoPesquisaInput, CapituloPesquisaInput>
                    cronograma,
            IRegraCalculoProgresso<AtividadeThesisFlow> regraProgresso,
            GerenciadorDependencias etapas,
            GerenciadorMedicoesThesisFlow gerenciadorMedicoes,
            VerificadorAtrasosThesisFlow verificadorAtrasos) {
        this.repository = repository;
        this.cronograma = cronograma;
        this.regraProgresso = regraProgresso;
        this.etapas = etapas;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
    }

    // ======= vvv hot spots vvv =======

    @Transactional
    public ImportacaoTccOutput importarJson(EstruturaTccImportada estrutura) {
        return importar(new ImportadorEstruturaTccJson(estrutura));
    }

    @Transactional
    public ImportacaoTccOutput importarMarkdown(String conteudoMarkdown) {
        return importar(new ImportadorSumarioMarkdown(conteudoMarkdown));
    }

    @Transactional
    public CapituloPesquisaOutput apontarAvanco(UUID projetoId, UUID capituloId, MedicaoInput input) {
        gerenciadorMedicoes.registrarMedicao(projetoId, capituloId, input);
        return buscarCapituloPorId(projetoId, capituloId);
    }

    @Transactional
    public CapituloPesquisaOutput validarPaginas(
            UUID projetoId, UUID capituloId, BigDecimal paginasValidadas, String observacao) {
        gerenciadorMedicoes.validarPaginas(projetoId, capituloId, paginasValidadas, observacao);
        return buscarCapituloPorId(projetoId, capituloId);
    }

    @Transactional
    public PlanoReprogramacao analisarAtraso(UUID projetoId, AtrasoPesquisaInput input) {
        return verificadorAtrasos.analisarAtraso(projetoId, input);
    }

    @Transactional
    public List<CapituloPesquisaOutput> aplicarAdiantamento(
            UUID projetoId, UUID capituloAtrasadoId, UUID capituloAdiantadoId) {
        verificadorAtrasos.aplicarAdiantamento(projetoId, capituloAtrasadoId, capituloAdiantadoId);
        return listarCapitulos(projetoId);
    }

    // ======= ^^^ hot spots ^^^ =======

    // ======= vvv frozen spots vvv ======

    @Transactional
    public ProjetoPesquisaOutput criar(ProjetoPesquisaInput input) {
        return toOutput(cronograma.criarProjeto(input));
    }

    public List<ProjetoPesquisaOutput> listar() {
        return repository.findAll().stream().map(this::toOutput).toList();
    }

    public ProjetoPesquisaOutput buscarPorId(UUID id) {
        return toOutput(obter(id));
    }

    @Transactional
    public BlocoPesquisaOutput criarBloco(UUID projetoId, BlocoPesquisaInput input) {
        AgrupamentoThesisFlow bloco = (AgrupamentoThesisFlow)
                cronograma.criarGrupo(projetoId, input.nome(), input.codigo(), null, input.posicao());
        bloco.definirEmenta(input.ementa());
        return toOutput(bloco);
    }

    public List<BlocoPesquisaOutput> listarBlocos(UUID projetoId) {
        return obter(projetoId).getCronogramas().stream()
                .filter(AgrupamentoThesisFlow.class::isInstance)
                .map(AgrupamentoThesisFlow.class::cast)
                .sorted((a, b) -> Double.compare(a.getPosicao(), b.getPosicao()))
                .map(this::toOutput)
                .toList();
    }

    @Transactional
    public CapituloPesquisaOutput criarCapitulo(UUID projetoId, CapituloPesquisaInput input) {
        AtividadeThesisFlow secao = cronograma.adicionarAtividade(projetoId, input, input.idBloco());
        return toOutput(secao, (ProjetoThesisFlow) secao.getProjeto());
    }

    public List<CapituloPesquisaOutput> listarCapitulos(UUID projetoId) {
        ProjetoThesisFlow projeto = obter(projetoId);
        return projeto.getCapitulos().stream().map(s -> toOutput(s, projeto)).toList();
    }

    public CapituloPesquisaOutput buscarCapituloPorId(UUID projetoId, UUID capituloId) {
        ProjetoThesisFlow projeto = obter(projetoId);
        return toOutput(obterSecao(projeto, capituloId), projeto);
    }

    @Transactional
    public DependenciaPesquisaOutput criarDependencia(UUID projetoId, DependenciaPesquisaInput input) {
        ProjetoThesisFlow projeto = obter(projetoId);
        AtividadeThesisFlow predecessora = obterSecao(projeto, input.idPredecessora());
        AtividadeThesisFlow sucessora = obterSecao(projeto, input.idSucessora());
        Dependencia dependencia = cronograma.cadastrarDependencia(
                projeto, predecessora, sucessora, input.tipo(), null, input.obrigatoria());
        return toOutput(dependencia);
    }

    public List<DependenciaPesquisaOutput> listarDependencias(UUID projetoId) {
        obter(projetoId);
        return cronograma.listarDependencias(projetoId).stream()
                .map(this::toOutput)
                .toList();
    }

    // ======= ^^^ frozen spots ^^^ ======

    /**
     * O importador (hot spot) lê a estrutura e o GerenciadorCronograma grava o projeto e cadastra os vínculos. Roda
     * dentro da transação de importarJson/importarMarkdown: um ciclo na estrutura desfaz a gravação do projeto.
     */
    private ImportacaoTccOutput importar(ImportadorEstruturaTcc importador) {
        ProjetoThesisFlow salvo = cronograma.importar(importador);
        return new ImportacaoTccOutput(
                salvo.getId(),
                salvo.getDescricao(),
                importador.getQuantidadeBlocos(),
                importador.getQuantidadeSecoes(),
                importador.getVinculos().size());
    }

    private ProjetoThesisFlow obter(UUID id) {
        return repository
                .findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Projeto de pesquisa com ID %s não foi encontrado".formatted(id)));
    }

    private static AtividadeThesisFlow obterSecao(ProjetoThesisFlow projeto, UUID secaoId) {
        return projeto.getCapitulos().stream()
                .filter(s -> s.getId().equals(secaoId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Seção com ID %s não foi encontrada no projeto".formatted(secaoId)));
    }

    private ProjetoPesquisaOutput toOutput(ProjetoThesisFlow p) {
        return new ProjetoPesquisaOutput(
                p.getId(),
                p.getDescricao(),
                p.getStatus(),
                p.getAutor(),
                p.getOrientador(),
                p.getPrograma(),
                p.getCapitulos().size(),
                p.totalMetaPaginas(),
                p.totalPaginasValidadas(),
                p.calcularProgressoGlobal(regraProgresso));
    }

    private BlocoPesquisaOutput toOutput(AgrupamentoThesisFlow b) {
        return new BlocoPesquisaOutput(
                b.getId(), b.getCodigo(), b.getNome(), b.getEmenta(), b.getProgressoConsolidado());
    }

    private CapituloPesquisaOutput toOutput(AtividadeThesisFlow s, ProjetoThesisFlow projeto) {
        return new CapituloPesquisaOutput(
                s.getId(),
                s.getCodigo(),
                s.getNome(),
                s.getTipo(),
                s.getNatureza(),
                s.getPai() == null ? null : s.getPai().getId(),
                s.getMetaQuantidade(),
                s.getUnidadeMedida(),
                s.getPesoEstimado(),
                s.isRequerComiteEtica(),
                s.isRequerCluster(),
                s.isMedidaEmPaginas(),
                s.quantidadeExecutadaAtual(),
                s.getPaginasValidadas(),
                s.obterPercentualAtual(),
                regraProgresso.calcularPeso(s, projeto),
                etapas.validarPrecedencias(s));
    }

    private DependenciaPesquisaOutput toOutput(Dependencia d) {
        return new DependenciaPesquisaOutput(
                d.getId(),
                d.getPredecessora().getId(),
                d.getPredecessora().getCodigo(),
                d.getSucessora().getId(),
                d.getSucessora().getCodigo(),
                d.getTipo(),
                d.isObrigatoria());
    }
}
