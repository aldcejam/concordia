package br.com.concordia.apps.devflow.controllers.projeto;

import br.com.concordia.apps.devflow.controllers.projeto.http.DependenciaBacklogRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.DependenciaBacklogResponse;
import br.com.concordia.apps.devflow.controllers.projeto.http.EpicoRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.EpicoResponse;
import br.com.concordia.apps.devflow.controllers.projeto.http.ProjetoSoftwareRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.ProjetoSoftwareResponse;
import br.com.concordia.apps.devflow.controllers.projeto.http.UserStoryRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.UserStoryResponse;
import br.com.concordia.apps.devflow.services.projeto.CronogramaSoftwareService;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryOutput;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints estruturais do cronograma do DevFlow: projetos, épicos, itens do backlog e dependências. */
@RestController
@RequestMapping("/api/devflow/projetos")
@Tag(name = "DevFlow — Cronograma", description = "Estrutura de projetos, épicos, itens do backlog e dependências")
public class CronogramaSoftwareController {

    private final CronogramaSoftwareService service;

    public CronogramaSoftwareController(CronogramaSoftwareService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProjetoSoftwareResponse> criar(@RequestBody @Valid ProjetoSoftwareRequest request) {
        ProjetoSoftwareOutput output = service.criar(
                new ProjetoSoftwareInput(request.descricao(), request.velocityPontos(), request.repositorio()));
        return ResponseEntity.created(URI.create("/api/devflow/projetos/" + output.id()))
                .body(ProjetoSoftwareResponse.from(output));
    }

    @GetMapping
    public ResponseEntity<List<ProjetoSoftwareResponse>> listar() {
        return ResponseEntity.ok(
                service.listar().stream().map(ProjetoSoftwareResponse::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjetoSoftwareResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(ProjetoSoftwareResponse.from(service.buscarPorId(id)));
    }

    @PostMapping("/{id}/epicos")
    public ResponseEntity<EpicoResponse> criarEpico(@PathVariable UUID id, @RequestBody @Valid EpicoRequest request) {
        EpicoOutput output = service.criarEpico(
                id, new EpicoInput(request.chave(), request.nome(), request.objetivo(), request.posicao()));
        return ResponseEntity.created(URI.create("/api/devflow/projetos/%s/epicos/%s".formatted(id, output.id())))
                .body(EpicoResponse.from(output));
    }

    @GetMapping("/{id}/epicos")
    public ResponseEntity<List<EpicoResponse>> listarEpicos(@PathVariable UUID id) {
        return ResponseEntity.ok(
                service.listarEpicos(id).stream().map(EpicoResponse::from).toList());
    }

    @PostMapping("/{id}/itens")
    public ResponseEntity<UserStoryResponse> criarItem(
            @PathVariable UUID id, @RequestBody @Valid UserStoryRequest request) {
        UserStoryOutput output = service.criarItem(
                id,
                new UserStoryInput(
                        request.chave(),
                        request.titulo(),
                        request.descricao(),
                        request.tipo(),
                        request.storyPoints(),
                        request.valorNegocio(),
                        request.squad(),
                        request.branch(),
                        request.horasEstimadas(),
                        request.criteriosAceite(),
                        request.inicio(),
                        request.prazoEsperadoDias(),
                        request.idEpico(),
                        request.posicao()));
        return ResponseEntity.created(URI.create("/api/devflow/projetos/%s/itens/%s".formatted(id, output.id())))
                .body(UserStoryResponse.from(output));
    }

    @GetMapping("/{id}/itens")
    public ResponseEntity<List<UserStoryResponse>> listarItens(@PathVariable UUID id) {
        return ResponseEntity.ok(
                service.listarItens(id).stream().map(UserStoryResponse::from).toList());
    }

    @GetMapping("/{id}/itens/{itemId}")
    public ResponseEntity<UserStoryResponse> buscarItemPorId(@PathVariable UUID id, @PathVariable UUID itemId) {
        return ResponseEntity.ok(UserStoryResponse.from(service.buscarItemPorId(id, itemId)));
    }

    @PostMapping("/{id}/dependencias")
    public ResponseEntity<DependenciaBacklogResponse> criarDependencia(
            @PathVariable UUID id, @RequestBody @Valid DependenciaBacklogRequest request) {
        DependenciaBacklogOutput output = service.criarDependencia(
                id,
                new DependenciaBacklogInput(
                        request.idPredecessora(), request.idSucessora(), request.tipo(), request.obrigatoria()));
        return ResponseEntity.created(URI.create("/api/devflow/projetos/%s/dependencias/%s".formatted(id, output.id())))
                .body(DependenciaBacklogResponse.from(output));
    }

    @GetMapping("/{id}/dependencias")
    public ResponseEntity<List<DependenciaBacklogResponse>> listarDependencias(@PathVariable UUID id) {
        return ResponseEntity.ok(service.listarDependencias(id).stream()
                .map(DependenciaBacklogResponse::from)
                .toList());
    }
}
