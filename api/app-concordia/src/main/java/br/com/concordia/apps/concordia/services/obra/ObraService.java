package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.RegraLiberacao;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorEapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorObra;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorPlanilhaSinapi;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.EapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.PlanilhaOrcamento;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.hot.medicao.GerenciadorMedicoesObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput.EtapaResumo;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.MedicaoOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ResultadoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import br.com.concordia.apps.concordia.services.obra.dtos.VinculoEtapaOutput;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class ObraService {

    private final IObraRepository obraRepository;
    private final IEmpresaRepository empresaRepository;
    private final IObraMapper mapper;
    private final IDependenciaRepository dependenciaRepository;
    private final IRegraCalculoProgresso<AtividadeObra> regraProgresso;
    private final GerenciadorCronograma<ProjetoObra, AtividadeObra, ObraInput, EtapaInput> cronograma;
    private final GerenciadorMedicoesObra gerenciadorMedicoes;
    private final VerificadorAtrasosObra verificadorAtrasos;
    private final LeitorArquivoImportacao leitor;

    public ObraService(
            IObraRepository obraRepository,
            IEmpresaRepository empresaRepository,
            IObraMapper mapper,
            IDependenciaRepository dependenciaRepository,
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorCronograma<ProjetoObra, AtividadeObra, ObraInput, EtapaInput> cronograma,
            GerenciadorMedicoesObra gerenciadorMedicoes,
            VerificadorAtrasosObra verificadorAtrasos,
            LeitorArquivoImportacao leitor) {
        this.leitor = leitor;
        this.obraRepository = obraRepository;
        this.empresaRepository = empresaRepository;
        this.mapper = mapper;
        this.dependenciaRepository = dependenciaRepository;
        this.regraProgresso = regraProgresso;
        this.cronograma = cronograma;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
    }

    // ======= vvv hot spots vvv =======

    public ResumoImportacao resumir(@Valid ArquivoImportacao arquivo) {
        return importador(arquivo, null, null).validar();
    }

    @Transactional
    public ResultadoImportacao importar(@Valid ArquivoImportacao arquivo, DadosObraImportacao dados) {
        ImportadorObra importador = importador(arquivo, dados, obterEmpresa(dados.idEmpresa()));
        ResumoImportacao resumo = importador.validar();
        ProjetoObra salva = cronograma.importar(importador);
        return new ResultadoImportacao(salva.getId(), salva.getDescricao(), resumo);
    }

    @Transactional
    public EtapaOutput registrarMedicao(UUID obraId, UUID etapaId, MedicaoInput input) {
        gerenciadorMedicoes.registrarMedicao(obraId, etapaId, input);
        return buscarEtapaPorId(obraId, etapaId);
    }

    @Transactional
    public PlanoReprogramacao analisarAtraso(UUID obraId, SugestaoAtrasoInput input) {
        return verificadorAtrasos.analisarAtraso(obraId, input);
    }

    @Transactional
    public List<EtapaOutput> reordenarEtapa(UUID obraId, UUID etapaAtrasadaId, UUID etapaAdiantadaId) {
        verificadorAtrasos.aplicarAdiantamento(obraId, etapaAtrasadaId, etapaAdiantadaId);
        return listarEtapas(obraId);
    }

    // ======= ^^^ hot spots ^^^ =======

    // ======= vvv frozen spots vvv ======

    @Transactional
    public ObraOutput criar(ObraInput request) {
        return mapper.toOutputDto(cronograma.criarProjeto(request));
    }

    @Transactional(readOnly = true)
    public List<ObraOutput> listar() {
        List<ProjetoObra> obras = obraRepository.findAll();
        return mapper.toOutputDto(obras);
    }

    @Transactional(readOnly = true)
    public ObraOutput buscarPorId(UUID id) {
        ProjetoObra obra = obraRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id)));
        return mapper.toOutputDto(obra);
    }

    @Transactional
    public ObraOutput atualizar(UUID id, ObraInput request) {
        ProjetoObra obra = obterObra(id);
        Empresa empresa = obterEmpresa(request.idEmpresa());
        obra.atualizar(request.descricao(), request.uf(), request.fusoHorario(), empresa);

        return mapper.toOutputDto(obra);
    }

    @Transactional
    public ObraOutput atualizarParcial(UUID id, ObraInput request) {
        ProjetoObra obra = obterObra(id);
        Empresa empresa = obterEmpresa(request.idEmpresa());
        obra.atualizarParcial(request.descricao(), request.uf(), request.fusoHorario(), empresa);

        return mapper.toOutputDto(obra);
    }

    @Transactional
    public void deletar(UUID id) {
        if (!obraRepository.existsById(id)) {
            throw new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id));
        }
        obraRepository.deleteById(id);
    }

    @Transactional
    public EtapaOutput criarEtapa(UUID obraId, EtapaInput request) {
        AtividadeObra item = cronograma.adicionarAtividade(obraId, request, request.idItemPai());
        return toEtapaOutput(item, contexto((ProjetoObra) item.getProjeto()));
    }

    @Transactional(readOnly = true)
    public List<EtapaOutput> listarEtapas(UUID obraId) {
        ProjetoObra obra = obterObra(obraId);
        ObraService.ContextoEtapas contexto = contexto(obra);
        return obra.getItensSinapi().stream()
                .map(item -> toEtapaOutput(item, contexto))
                .toList();
    }

    @Transactional(readOnly = true)
    public EtapaOutput buscarEtapaPorId(UUID obraId, UUID etapaId) {
        ProjetoObra obra = obterObra(obraId);
        AtividadeObra item = obra.getItensSinapi().stream()
                .filter(eap -> eap.getId().equals(etapaId))
                .findFirst()
                .orElseThrow(() ->
                        new EntityNotFoundException("Etapa com ID %s não foi encontrada na obra".formatted(etapaId)));
        return toEtapaOutput(item, contexto(obra));
    }

    @Transactional
    public EtapaOutput atualizarOrcamentoEtapa(UUID obraId, UUID etapaId, EtapaInput request) {
        ProjetoObra obra = obterObra(obraId);
        AtividadeObra item = obra.getItensSinapi().stream()
                .filter(eap -> eap.getId().equals(etapaId))
                .findFirst()
                .orElseThrow(() ->
                        new EntityNotFoundException("Etapa com ID %s não foi encontrada na obra".formatted(etapaId)));
        item.atualizarDadosOrcamento(
                request.nome(),
                request.codigoEap(),
                request.bancoOrcamento(),
                request.codigoComposicao(),
                request.tipoComposicao(),
                request.macroetapa(),
                request.unidadeOrcamento(),
                request.quantidadeOrcada(),
                request.valorUnitarioOrcado(),
                request.valorUnitarioBase(),
                request.percentualBdi(),
                request.valorTotalOrcado());
        return toEtapaOutput(item, contexto(obra));
    }

    @Transactional(readOnly = true)
    public List<DependenciaOutput> listarDependencias(UUID obraId) {
        Map<UUID, AtividadeObra> etapas = etapasPorId(obterObra(obraId));
        return cronograma.listarDependencias(obraId).stream()
                .sorted(Comparator.comparing((Dependencia d) -> posicao(etapas, d.getSucessora()))
                        .thenComparing(d -> posicao(etapas, d.getPredecessora())))
                .map(dependencia -> toDependenciaOutput(dependencia, etapas))
                .toList();
    }

    @Transactional
    public DependenciaOutput criarDependencia(UUID obraId, DependenciaInput input) {
        ProjetoObra obra = obterObra(obraId);
        Map<UUID, AtividadeObra> etapas = etapasPorId(obra);
        AtividadeObra predecessora = obterEtapa(etapas, input.predecessoraId(), "predecessora");
        AtividadeObra sucessora = obterEtapa(etapas, input.sucessoraId(), "sucessora");
        Dependencia dependencia = cronograma.cadastrarDependencia(
                obra, predecessora, sucessora, input.tipo(), input.desfasamentoDias(), input.obrigatoria());
        return toDependenciaOutput(dependencia, etapas);
    }

    @Transactional
    public DependenciaOutput atualizarDependencia(UUID obraId, UUID dependenciaId, DependenciaInput input) {
        Map<UUID, AtividadeObra> etapas = etapasPorId(obterObra(obraId));
        Dependencia dependencia = cronograma.atualizarDependencia(
                obraId, dependenciaId, input.tipo(), input.desfasamentoDias(), input.obrigatoria());
        return toDependenciaOutput(dependencia, etapas);
    }

    @Transactional
    public void removerDependencia(UUID obraId, UUID dependenciaId) {
        cronograma.removerDependencia(obraId, dependenciaId);
    }

    // ======= ^^^ frozen spots ^^^ ======

    private ImportadorObra importador(ArquivoImportacao arquivo, DadosObraImportacao dados, Empresa empresa) {
        return switch (leitor.ler(arquivo)) {
            case PlanilhaOrcamento planilha -> new ImportadorPlanilhaSinapi(planilha, dados, empresa);
            case EapCsv eap -> new ImportadorEapCsv(eap.linhas(), dados, empresa);
        };
    }

    private @NonNull ProjetoObra obterObra(UUID id) {
        return obraRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id)));
    }

    private @Nullable Empresa obterEmpresa(UUID id) {
        Empresa empresa = null;
        if (id != null) {
            empresa = empresaRepository
                    .findById(id)
                    .orElseThrow(() ->
                            new EntityNotFoundException("Empresa com ID %s não foi encontrada no banco".formatted(id)));
        }
        return empresa;
    }

    private record ContextoEtapas(
            ProjetoObra obra,
            Map<UUID, AtividadeObra> itensPorEtapa,
            Map<UUID, List<Dependencia>> porSucessora,
            Map<UUID, List<Dependencia>> porPredecessora) {

        List<String> predecessorasPendentes(UUID etapaId) {
            return porSucessora.getOrDefault(etapaId, List.of()).stream()
                    .filter(Dependencia::isObrigatoria)
                    .filter(d -> !RegraLiberacao.estaSatisfeita(
                            d.getTipo(), d.getPredecessora().obterPercentualAtual()))
                    .map(d -> {
                        AtividadeObra item =
                                itensPorEtapa.get(d.getPredecessora().getId());
                        return item == null || item.getCodigo() == null
                                ? d.getPredecessora().getDescricao()
                                : item.getCodigo();
                    })
                    .toList();
        }

        VinculoEtapaOutput vinculo(Dependencia dependencia, boolean ladoPredecessora) {
            Atividade outra = ladoPredecessora ? dependencia.getPredecessora() : dependencia.getSucessora();
            AtividadeObra item = itensPorEtapa.get(outra.getId());
            return new VinculoEtapaOutput(
                    dependencia.getId(),
                    outra.getId(),
                    item == null ? null : item.getCodigo(),
                    item == null ? outra.getDescricao() : item.getNome(),
                    dependencia.getTipo(),
                    dependencia.getDesfasamentoDias(),
                    dependencia.isObrigatoria(),
                    RegraLiberacao.estaSatisfeita(
                            dependencia.getTipo(), dependencia.getPredecessora().obterPercentualAtual()));
        }
    }

    private ContextoEtapas contexto(ProjetoObra obra) {
        List<AtividadeObra> itens = obra.getItensSinapi();
        List<Dependencia> dependencias =
                obra.getId() == null ? List.<Dependencia>of() : dependenciaRepository.findByProjetoId(obra.getId());
        return new ContextoEtapas(
                obra,
                itens.stream().collect(Collectors.toMap(AtividadeObra::getId, Function.identity(), (a, b) -> a)),
                dependencias.stream()
                        .collect(Collectors.groupingBy(d -> d.getSucessora().getId())),
                dependencias.stream()
                        .collect(Collectors.groupingBy(d -> d.getPredecessora().getId())));
    }

    private EtapaOutput toEtapaOutput(AtividadeObra item, ContextoEtapas contexto) {
        BigDecimal peso = regraProgresso.calcularPeso(item, contexto.obra());
        List<VinculoEtapaOutput> predecessoras = contexto.porSucessora().getOrDefault(item.getId(), List.of()).stream()
                .map(d -> contexto.vinculo(d, true))
                .toList();
        List<VinculoEtapaOutput> sucessoras = contexto.porPredecessora().getOrDefault(item.getId(), List.of()).stream()
                .map(d -> contexto.vinculo(d, false))
                .toList();
        List<MedicaoOutput> medicoes =
                item.getMedicoes().stream().map(this::toMedicaoOutput).toList();
        Medicao ultimaMedicao = item.getMedicoes().isEmpty()
                ? null
                : item.getMedicoes().get(item.getMedicoes().size() - 1);

        return new EtapaOutput(
                item.getId(),
                item.getId(),
                item.getPai() == null ? null : item.getPai().getId(),
                item.getNome(),
                item.getDescricao(),
                item.getPosicao(),
                item.getInicio(),
                item.getFim(),
                item.getPrazoEsperadoDias(),
                ultimaMedicao == null ? BigDecimal.ZERO : ultimaMedicao.getPercentualExecutado(),
                ultimaMedicao == null ? BigDecimal.ZERO : ultimaMedicao.getQuantidadeExecutada(),
                ultimaMedicao == null ? null : ultimaMedicao.getMotivoAtraso(),
                ultimaMedicao == null ? null : ultimaMedicao.getDiasAtraso(),
                item.getCodigo(),
                item.getBancoOrcamento(),
                item.getCodigoComposicao(),
                item.getTipoComposicao(),
                item.getMacroetapa(),
                item.getUnidadeOrcamento(),
                item.getQuantidadeOrcada(),
                item.getValorUnitarioOrcado(),
                item.getValorUnitarioBase(),
                item.getPercentualBdi(),
                item.getValorTotalOrcado(),
                medicoes,
                peso,
                !contexto.predecessorasPendentes(item.getId()).isEmpty(),
                predecessoras,
                sucessoras);
    }

    private MedicaoOutput toMedicaoOutput(Medicao medicao) {
        return new MedicaoOutput(
                medicao.getId(),
                medicao.getPercentualExecutado(),
                medicao.getQuantidadeExecutada(),
                medicao.getObservacao(),
                medicao.getMotivoAtraso(),
                medicao.getDiasAtraso(),
                medicao.getRegistradaEm());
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

    private static DependenciaOutput toDependenciaOutput(Dependencia dependencia, Map<UUID, AtividadeObra> etapas) {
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
