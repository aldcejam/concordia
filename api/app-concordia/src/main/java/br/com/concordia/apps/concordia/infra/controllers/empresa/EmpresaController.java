package br.com.concordia.apps.concordia.infra.controllers.empresa;

import br.com.concordia.apps.concordia.infra.controllers.empresa.dtos.EmpresaParcialRequest;
import br.com.concordia.apps.concordia.infra.controllers.empresa.dtos.EmpresaRequest;
import br.com.concordia.apps.concordia.infra.controllers.empresa.dtos.EmpresaResponse;
import br.com.concordia.apps.concordia.infra.controllers.empresa.mappers.IEmpresaInfraMapper;
import br.com.concordia.apps.concordia.services.empresa.EmpresaService;
import br.com.concordia.apps.concordia.services.empresa.dtos.EmpresaOutput;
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
@RequestMapping("/api/empresas")
@Tag(name = "Empresas")
public class EmpresaController {

    private final EmpresaService service;
    private final IEmpresaInfraMapper mapper;

    public EmpresaController(EmpresaService service, IEmpresaInfraMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<EmpresaResponse> criar(
            @RequestBody @Valid EmpresaRequest request, UriComponentsBuilder uriBuilder) {
        EmpresaOutput output = service.criar(mapper.toInputDto(request));

        URI uri = uriBuilder
                .path("/api/empresas/{id}")
                .buildAndExpand(output.id())
                .encode()
                .toUri();

        return ResponseEntity.created(uri).body(mapper.toResponseDto(output));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaResponse> buscarPorId(@PathVariable @Valid UUID id) {
        return ResponseEntity.ok(mapper.toResponseDto(service.buscarPorId(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmpresaResponse> atualizar(
            @PathVariable @Valid UUID id, @RequestBody @Valid EmpresaRequest request) {
        return ResponseEntity.ok(mapper.toResponseDto(service.atualizar(id, mapper.toInputDto(request))));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<EmpresaResponse> atualizarParcial(
            @PathVariable @Valid UUID id, @RequestBody @Valid EmpresaParcialRequest request) {
        return ResponseEntity.ok(mapper.toResponseDto(service.atualizarParcial(id, mapper.toInputDto(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable @Valid UUID id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<EmpresaResponse>> listar() {
        return ResponseEntity.ok(mapper.toResponseDto(service.listar()));
    }
}
