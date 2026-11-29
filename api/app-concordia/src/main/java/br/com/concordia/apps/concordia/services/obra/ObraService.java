package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.entities.Medicao;
import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.RegraLiberacao;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.MedicaoOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.VinculoEtapaOutput;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ObraService {

    private final IObraRepository obraRepository;
    private final IEmpresaRepository empresaRepository;
    private final IObraMapper mapper;
    private final IDependenciaRepository dependenciaRepository;
    private final IRegraCalculoProgresso<AtividadeObra> regraProgresso;
    private final GerenciadorCronograma<ProjetoObra, AtividadeObra> cronograma;

    public ObraService(
            IObraRepository obraRepository,
            IEmpresaRepository empresaRepository,
            IObraMapper mapper,
            IDependenciaRepository dependenciaRepository,
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorCronograma<ProjetoObra, AtividadeObra> cronograma) {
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
        var obra = obraRepository
                .findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(id)));
        return mapper.toOutputDto(obra);
    }

    @Transactional
    public ObraOutput atualizar(UUID id, ObraInput request) {
        var obra = obterObra(id);
        Empresa empresa = obterEmpresa(request.idEmpresa());
        obra.atualizar(request.descricao(), request.uf(), request.fusoHorario(), empresa);

        return mapper.toOutputDto(obra);
    }

    @Transactional
    public ObraOutput atualizarParcial(UUID id, ObraInput request) {
        var obra = obterObra(id);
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
        var obras = obraRepository.findAll();
        return mapper.toOutputDto(obras);
    }

    @Transactional(readOnly = true)
    public List<EtapaOutput> listarEtapas(UUID obraId) {
        var obra = obterObra(obraId);
        var contexto = contexto(obra);
        return obra.getItensSinapi().stream()
                .map(item -> toEtapaOutput(item, contexto))
                .toList();
    }

    @Transactional
    public EtapaOutput criarEtapa(UUID obraId, EtapaInput request) {
        var item = cronograma.adicionarAtividade(obraId, request, request.idItemPai());
        return toEtapaOutput(item, contexto((ProjetoObra) item.getProjeto()));
    }

    @Transactional
    public EtapaOutput atualizarOrcamentoEtapa(UUID obraId, UUID etapaId, EtapaInput request) {
        var obra = obterObra(obraId);
        var item = obra.getItensSinapi().stream()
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
        var obra = obterObra(obraId);
        var item = obra.getItensSinapi().stream()
                .filter(eap -> eap.getId().equals(etapaId))
                .findFirst()
                .orElseThrow(() ->
                        new EntityNotFoundException("Etapa com ID %s não foi encontrada na obra".formatted(etapaId)));
        return toEtapaOutput(item, contexto(obra));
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
                        var item = itensPorEtapa.get(d.getPredecessora().getId());
                        return item == null || item.getCodigo() == null
                                ? d.getPredecessora().getDescricao()
                                : item.getCodigo();
                    })
                    .toList();
        }

        VinculoEtapaOutput vinculo(Dependencia dependencia, boolean ladoPredecessora) {
            var outra = ladoPredecessora ? dependencia.getPredecessora() : dependencia.getSucessora();
            var item = itensPorEtapa.get(outra.getId());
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
        var itens = obra.getItensSinapi();
        var dependencias =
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
        var peso = regraProgresso.calcularPeso(item, contexto.obra());
        var predecessoras = contexto.porSucessora().getOrDefault(item.getId(), List.of()).stream()
                .map(d -> contexto.vinculo(d, true))
                .toList();
        var sucessoras = contexto.porPredecessora().getOrDefault(item.getId(), List.of()).stream()
                .map(d -> contexto.vinculo(d, false))
                .toList();
        var medicoes = item.getMedicoes().stream().map(this::toMedicaoOutput).toList();
        var ultimaMedicao = item.getMedicoes().isEmpty()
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
