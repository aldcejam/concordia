package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.RegraLiberacao;
import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.importacao.EapCsvBuilder;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportacaoObraBuilder;
import br.com.concordia.apps.concordia.services.hot.importacao.PlanilhaSinapiBuilder;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.EapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.PlanilhaOrcamento;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.MedicaoOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ResultadoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.VinculoEtapaOutput;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final ImportadorCronogramaDirector director;
    private final LeitorArquivoImportacao leitor;

    public ObraService(
            IObraRepository obraRepository,
            IEmpresaRepository empresaRepository,
            IObraMapper mapper,
            IDependenciaRepository dependenciaRepository,
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorCronograma<ProjetoObra, AtividadeObra, ObraInput, EtapaInput> cronograma) {
        this(
                obraRepository,
                empresaRepository,
                mapper,
                dependenciaRepository,
                regraProgresso,
                cronograma,
                new ImportadorCronogramaDirector(),
                null);
    }

    @Autowired
    public ObraService(
            IObraRepository obraRepository,
            IEmpresaRepository empresaRepository,
            IObraMapper mapper,
            IDependenciaRepository dependenciaRepository,
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorCronograma<ProjetoObra, AtividadeObra, ObraInput, EtapaInput> cronograma,
            ImportadorCronogramaDirector director,
            LeitorArquivoImportacao leitor) {
        this.director = director;
        this.leitor = leitor;
        this.obraRepository = obraRepository;
        this.empresaRepository = empresaRepository;
        this.mapper = mapper;
        this.dependenciaRepository = dependenciaRepository;
        this.regraProgresso = regraProgresso;
        this.cronograma = cronograma;
    }

    @Transactional
    public ObraOutput criar(ObraInput request) {
        return mapper.toOutputDto(cronograma.criarProjeto(request));
    }

    @Transactional(readOnly = true)
    public ObraOutput consultar(UUID id) {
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

    @Transactional(readOnly = true)
    public List<ObraOutput> listar() {
        List<ProjetoObra> obras = obraRepository.findAll();
        return mapper.toOutputDto(obras);
    }

    /**
     * UC-OBR-001 — pré-visualização da importação: lê o arquivo (planilha Excel ou EAP em CSV), valida e devolve o
     * resumo da EAP sem persistir nada.
     */
    public ResumoImportacao resumir(@Valid ArquivoImportacao arquivo) {
        return builder(arquivo, null, null).validar();
    }

    /**
     * UC-OBR-001 — cria uma obra nova a partir do arquivo: o formato (pela extensão) só decide o parser e o builder;
     * o Director conduz a montagem e a obra é persistida com a EAP completa.
     */
    @Transactional
    public ResultadoImportacao importar(@Valid ArquivoImportacao arquivo, DadosObraImportacao dados) {
        ImportacaoObraBuilder builder = builder(arquivo, dados, obterEmpresa(dados.idEmpresa()));
        ResumoImportacao resumo = builder.validar();
        ProjetoObra obra = (ProjetoObra) director.construirCronograma(builder);
        ProjetoObra salva = obraRepository.save(obra);
        return new ResultadoImportacao(salva.getId(), salva.getDescricao(), resumo);
    }

    @Transactional(readOnly = true)
    public List<EtapaOutput> listarEtapas(UUID obraId) {
        ProjetoObra obra = obterObra(obraId);
        ObraService.ContextoEtapas contexto = contexto(obra);
        return obra.getItensSinapi().stream()
                .map(item -> toEtapaOutput(item, contexto))
                .toList();
    }

    @Transactional
    public EtapaOutput criarEtapa(UUID obraId, EtapaInput request) {
        AtividadeObra item = cronograma.adicionarAtividade(obraId, request, request.idItemPai());
        return toEtapaOutput(item, contexto((ProjetoObra) item.getProjeto()));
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
    public EtapaOutput consultarEtapa(UUID obraId, UUID etapaId) {
        ProjetoObra obra = obterObra(obraId);
        AtividadeObra item = obra.getItensSinapi().stream()
                .filter(eap -> eap.getId().equals(etapaId))
                .findFirst()
                .orElseThrow(() ->
                        new EntityNotFoundException("Etapa com ID %s não foi encontrada na obra".formatted(etapaId)));
        return toEtapaOutput(item, contexto(obra));
    }

    /**
     * O {@link LeitorArquivoImportacao} escolhe o parser pela extensão; aqui cada tipo de conteúdo vira o seu builder.
     * O {@code switch} é exaustivo sobre o tipo selado {@code ConteudoImportacao}: o restante da importação é igual.
     */
    private ImportacaoObraBuilder builder(ArquivoImportacao arquivo, DadosObraImportacao dados, Empresa empresa) {
        return switch (leitor.ler(arquivo)) {
            case PlanilhaOrcamento planilha -> new PlanilhaSinapiBuilder(planilha, dados, empresa);
            case EapCsv eap -> new EapCsvBuilder(eap.linhas(), dados, empresa);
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
}
