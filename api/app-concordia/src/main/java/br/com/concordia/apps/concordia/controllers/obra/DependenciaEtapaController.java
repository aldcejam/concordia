package br.com.concordia.apps.concordia.controllers.obra;

import br.com.concordia.apps.concordia.controllers.obra.dtos.DependenciaParcialRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.DependenciaRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.DependenciaResponse;
import br.com.concordia.apps.concordia.services.obra.ObraService;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.DependenciaOutput;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/obras/{id}/dependencias")
@Tag(name = "Dependências")
public class DependenciaEtapaController {

    private final ObraService service;

    public DependenciaEtapaController(ObraService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<DependenciaResponse>> listarDependencias(@PathVariable UUID id) {
        return ResponseEntity.ok(service.listarDependencias(id).stream()
                .map(DependenciaResponse::from)
                .toList());
    }

    @PostMapping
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

    @PatchMapping("/{dependenciaId}")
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

    @DeleteMapping("/{dependenciaId}")
    public ResponseEntity<Void> removerDependencia(@PathVariable UUID id, @PathVariable UUID dependenciaId) {
        service.removerDependencia(id, dependenciaId);
        return ResponseEntity.noContent().build();
    }
}
