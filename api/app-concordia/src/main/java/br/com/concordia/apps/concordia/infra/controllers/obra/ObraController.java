package br.com.concordia.apps.concordia.infra.controllers.obra;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.EtapaRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.EtapaResponse;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ImportacaoObraResponse;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.MedicaoRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ObraParcialRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ObraRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ObraResponse;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ReordenarEtapaRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.ReprogramacaoSimplificadaResponse;
import br.com.concordia.apps.concordia.infra.controllers.obra.dtos.SugestaoAtrasoRequest;
import br.com.concordia.apps.concordia.infra.controllers.obra.mappers.IObraInfraMapper;
import br.com.concordia.apps.concordia.infra.parsers.obra.csv.ObraCsvParser;
import br.com.concordia.apps.concordia.services.hot.medicao.GerenciadorMedicoesObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.ImportacaoObraService;
import br.com.concordia.apps.concordia.services.obra.ObraService;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/obras")
@Tag(name = "Obras")
public class ObraController {

    private final ObraService service;
    private final ImportacaoObraService importacaoService;
    private final GerenciadorMedicoesObra gerenciadorMedicoes;
    private final VerificadorAtrasosObra verificadorAtrasos;
    private final ObraCsvParser csvParser;
    private final IObraInfraMapper mapper;

    public ObraController(
            ObraService service,
            ImportacaoObraService importacaoService,
            GerenciadorMedicoesObra gerenciadorMedicoes,
            VerificadorAtrasosObra verificadorAtrasos,
            ObraCsvParser csvParser,
            IObraInfraMapper mapper) {
        this.service = service;
        this.importacaoService = importacaoService;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
        this.csvParser = csvParser;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<ObraResponse> criar(
            @RequestBody @Valid ObraRequest request, UriComponentsBuilder uriBuilder) {
        var output = service.criar(mapper.toInputDto(request));

        var uri = uriBuilder
                .path("/api/obras/{id}")
                .buildAndExpand(output.id())
                .encode()
                .toUri();

        return ResponseEntity.created(uri).body(mapper.toResponseDto(output));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObraResponse> consultar(@PathVariable @Valid UUID id) {
        return ResponseEntity.ok(mapper.toResponseDto(service.consultar(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ObraResponse> atualizar(
            @PathVariable @Valid UUID id, @RequestBody @Valid ObraRequest request) {
        return ResponseEntity.ok(mapper.toResponseDto(service.atualizar(id, mapper.toInputDto(request))));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ObraResponse> atualizarParcial(
            @PathVariable @Valid UUID id, @RequestBody @Valid ObraParcialRequest request) {
        return ResponseEntity.ok(mapper.toResponseDto(service.atualizarParcial(id, mapper.toInputDto(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable @Valid UUID id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<ObraResponse>> listar() {
        return ResponseEntity.ok(mapper.toResponseDto(service.listar()));
    }

    @GetMapping("/{id}/etapas")
    public ResponseEntity<List<EtapaResponse>> listarEtapas(@PathVariable UUID id) {
        return ResponseEntity.ok(
                service.listarEtapas(id).stream().map(EtapaResponse::from).toList());
    }

    @GetMapping("/{id}/etapas/{etapaId}")
    public ResponseEntity<EtapaResponse> consultarEtapa(@PathVariable UUID id, @PathVariable UUID etapaId) {
        return ResponseEntity.ok(EtapaResponse.from(service.consultarEtapa(id, etapaId)));
    }

    @PostMapping("/{id}/etapas")
    public ResponseEntity<EtapaResponse> criarEtapa(
            @PathVariable UUID id, @RequestBody @Valid EtapaRequest request, UriComponentsBuilder uriBuilder) {
        var output = service.criarEtapa(
                id,
                new EtapaInput(
                        request.nome(),
                        request.descricao(),
                        request.inicio(),
                        request.prazoEsperadoDias(),
                        request.idItemPai(),
                        request.posicao(),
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
                        request.valorTotalOrcado()));
        var uri = uriBuilder
                .path("/api/obras/{id}/etapas/{etapaId}")
                .buildAndExpand(id, output.id())
                .encode()
                .toUri();
        return ResponseEntity.created(uri).body(EtapaResponse.from(output));
    }

    @PatchMapping("/{id}/etapas/{etapaId}/orcamento")
    public ResponseEntity<EtapaResponse> atualizarDadosOrcamento(
            @PathVariable UUID id, @PathVariable UUID etapaId, @RequestBody @Valid EtapaRequest request) {
        var output = service.atualizarOrcamentoEtapa(
                id,
                etapaId,
                new EtapaInput(
                        request.nome(),
                        request.descricao(),
                        request.inicio(),
                        request.prazoEsperadoDias(),
                        request.idItemPai(),
                        request.posicao(),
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
                        request.valorTotalOrcado()));
        return ResponseEntity.ok(EtapaResponse.from(output));
    }

    @PostMapping("/{id}/etapas/{etapaId}/medicoes")
    public ResponseEntity<EtapaResponse> registrarMedicao(
            @PathVariable UUID id, @PathVariable UUID etapaId, @RequestBody @Valid MedicaoRequest request) {
        gerenciadorMedicoes.registrarMedicao(
                id,
                etapaId,
                new MedicaoInput(
                        request.percentualExecutado(),
                        request.quantidadeExecutada(),
                        request.observacao(),
                        request.motivoAtraso(),
                        request.diasAtraso()));
        return ResponseEntity.ok(EtapaResponse.from(service.consultarEtapa(id, etapaId)));
    }

    @PostMapping(value = "/{id}/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportacaoObraResponse> importar(
            @PathVariable @Valid UUID id, @RequestParam("arquivo") MultipartFile arquivo) throws IOException {
        if (arquivo.isEmpty()) {
            throw new IllegalArgumentException("O arquivo CSV não foi enviado ou está vazio.");
        }
        var input = csvParser.ler(arquivo.getInputStream());
        return ResponseEntity.ok(mapper.toResponseDto(importacaoService.importar(id, input)));
    }

    @PostMapping("/{id}/analise-atraso")
    public ResponseEntity<ReprogramacaoSimplificadaResponse> analisarAtraso(
            @PathVariable UUID id, @RequestBody @Valid SugestaoAtrasoRequest request) {
        var input = new SugestaoAtrasoInput(request.etapaId(), request.motivo(), request.diasAtraso());
        return ResponseEntity.ok(ReprogramacaoSimplificadaResponse.from(verificadorAtrasos.analisarAtraso(id, input)));
    }

    @PostMapping("/{id}/reordenar-etapa")
    public ResponseEntity<List<EtapaResponse>> reordenarEtapa(
            @PathVariable UUID id, @RequestBody @Valid ReordenarEtapaRequest request) {
        verificadorAtrasos.aplicarAdiantamento(id, request.etapaAtrasadaId(), request.etapaAdiantadaId());
        return ResponseEntity.ok(
                service.listarEtapas(id).stream().map(EtapaResponse::from).toList());
    }
}
