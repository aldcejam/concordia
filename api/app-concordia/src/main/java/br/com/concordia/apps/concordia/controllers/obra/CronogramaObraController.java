package br.com.concordia.apps.concordia.controllers.obra;

import br.com.concordia.apps.concordia.controllers.obra.dtos.DependenciaParcialRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.DependenciaRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.DependenciaResponse;
import br.com.concordia.apps.concordia.controllers.obra.dtos.EtapaRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.EtapaResponse;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ObraParcialRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ObraRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ObraResponse;
import br.com.concordia.apps.concordia.controllers.obra.mappers.IObraInfraMapper;
import br.com.concordia.apps.concordia.services.obra.CronogramaObraService;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraOutput;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/obras")
@Tag(name = "Obras — Cronograma")
public class CronogramaObraController {

    private final CronogramaObraService service;
    private final IObraInfraMapper mapper;

    public CronogramaObraController(CronogramaObraService service, IObraInfraMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<ObraResponse> criar(
            @RequestBody @Valid ObraRequest request, UriComponentsBuilder uriBuilder) {
        ObraOutput output = service.criar(mapper.toInputDto(request));

        URI uri = uriBuilder
                .path("/api/obras/{id}")
                .buildAndExpand(output.id())
                .encode()
                .toUri();

        return ResponseEntity.created(uri).body(mapper.toResponseDto(output));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObraResponse> buscarPorId(@PathVariable @Valid UUID id) {
        return ResponseEntity.ok(mapper.toResponseDto(service.buscarPorId(id)));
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
    public ResponseEntity<EtapaResponse> buscarEtapaPorId(@PathVariable UUID id, @PathVariable UUID etapaId) {
        return ResponseEntity.ok(EtapaResponse.from(service.buscarEtapaPorId(id, etapaId)));
    }

    @PostMapping("/{id}/etapas")
    public ResponseEntity<EtapaResponse> criarEtapa(
            @PathVariable UUID id, @RequestBody @Valid EtapaRequest request, UriComponentsBuilder uriBuilder) {
        EtapaOutput output = service.criarEtapa(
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
        URI uri = uriBuilder
                .path("/api/obras/{id}/etapas/{etapaId}")
                .buildAndExpand(id, output.id())
                .encode()
                .toUri();
        return ResponseEntity.created(uri).body(EtapaResponse.from(output));
    }

    @PatchMapping("/{id}/etapas/{etapaId}/orcamento")
    public ResponseEntity<EtapaResponse> atualizarDadosOrcamento(
            @PathVariable UUID id, @PathVariable UUID etapaId, @RequestBody @Valid EtapaRequest request) {
        EtapaOutput output = service.atualizarOrcamentoEtapa(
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

    @GetMapping("/{id}/dependencias")
    public ResponseEntity<List<DependenciaResponse>> listarDependencias(@PathVariable UUID id) {
        return ResponseEntity.ok(service.listarDependencias(id).stream()
                .map(DependenciaResponse::from)
                .toList());
    }

    @PostMapping("/{id}/dependencias")
    public ResponseEntity<DependenciaResponse> criarDependencia(
            @PathVariable UUID id, @RequestBody @Valid DependenciaRequest request, UriComponentsBuilder uriBuilder) {
        DependenciaOutput output = service.criarDependencia(
                id,
                new DependenciaInput(
                        request.predecessoraId(),
                        request.sucessoraId(),
                        request.tipo(),
                        request.desfasamentoDias(),
                        request.obrigatoria()));
        URI uri = uriBuilder
                .path("/api/obras/{id}/dependencias/{dependenciaId}")
                .buildAndExpand(id, output.id())
                .encode()
                .toUri();
        return ResponseEntity.created(uri).body(DependenciaResponse.from(output));
    }

    @PatchMapping("/{id}/dependencias/{dependenciaId}")
    public ResponseEntity<DependenciaResponse> atualizarDependencia(
            @PathVariable UUID id,
            @PathVariable UUID dependenciaId,
            @RequestBody @Valid DependenciaParcialRequest request) {
        DependenciaOutput output = service.atualizarDependencia(
                id,
                dependenciaId,
                new DependenciaInput(null, null, request.tipo(), request.desfasamentoDias(), request.obrigatoria()));
        return ResponseEntity.ok(DependenciaResponse.from(output));
    }

    @DeleteMapping("/{id}/dependencias/{dependenciaId}")
    public ResponseEntity<Void> removerDependencia(@PathVariable UUID id, @PathVariable UUID dependenciaId) {
        service.removerDependencia(id, dependenciaId);
        return ResponseEntity.noContent().build();
    }
}
