package br.com.concordia.apps.thesisflow.controllers.projeto;

import br.com.concordia.apps.thesisflow.controllers.projeto.http.BlocoPesquisaRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.BlocoPesquisaResponse;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.CapituloPesquisaRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.CapituloPesquisaResponse;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.DependenciaPesquisaRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.DependenciaPesquisaResponse;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.ProjetoPesquisaRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.ProjetoPesquisaResponse;
import br.com.concordia.apps.thesisflow.services.projeto.CronogramaPesquisaService;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaOutput;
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

/** Endpoints estruturais do cronograma do ThesisFlow: projetos de pesquisa, blocos, capítulos e dependências. */
@RestController
@RequestMapping("/api/thesisflow/projetos")
@Tag(name = "ThesisFlow — Cronograma", description = "Estrutura de monografias, blocos, capítulos e dependências")
public class CronogramaPesquisaController {

    private final CronogramaPesquisaService service;

    public CronogramaPesquisaController(CronogramaPesquisaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProjetoPesquisaResponse> criar(@RequestBody @Valid ProjetoPesquisaRequest request) {
        ProjetoPesquisaOutput output = service.criar(
                new ProjetoPesquisaInput(request.titulo(), request.autor(), request.orientador(), request.programa()));
        return ResponseEntity.created(URI.create("/api/thesisflow/projetos/" + output.id()))
                .body(ProjetoPesquisaResponse.from(output));
    }

    @GetMapping
    public ResponseEntity<List<ProjetoPesquisaResponse>> listar() {
        return ResponseEntity.ok(
                service.listar().stream().map(ProjetoPesquisaResponse::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjetoPesquisaResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(ProjetoPesquisaResponse.from(service.buscarPorId(id)));
    }

    @PostMapping("/{id}/blocos")
    public ResponseEntity<BlocoPesquisaResponse> criarBloco(
            @PathVariable UUID id, @RequestBody @Valid BlocoPesquisaRequest request) {
        BlocoPesquisaOutput output = service.criarBloco(
                id, new BlocoPesquisaInput(request.codigo(), request.nome(), request.ementa(), request.posicao()));
        return ResponseEntity.created(URI.create("/api/thesisflow/projetos/%s/blocos/%s".formatted(id, output.id())))
                .body(BlocoPesquisaResponse.from(output));
    }

    @GetMapping("/{id}/blocos")
    public ResponseEntity<List<BlocoPesquisaResponse>> listarBlocos(@PathVariable UUID id) {
        return ResponseEntity.ok(service.listarBlocos(id).stream()
                .map(BlocoPesquisaResponse::from)
                .toList());
    }

    @PostMapping("/{id}/capitulos")
    public ResponseEntity<CapituloPesquisaResponse> criarCapitulo(
            @PathVariable UUID id, @RequestBody @Valid CapituloPesquisaRequest request) {
        CapituloPesquisaOutput output = service.criarCapitulo(
                id,
                new CapituloPesquisaInput(
                        request.codigo(),
                        request.titulo(),
                        request.descricao(),
                        request.tipo(),
                        request.natureza(),
                        request.metaQuantidade(),
                        request.unidadeMedida(),
                        request.pesoEstimado(),
                        Boolean.TRUE.equals(request.requerComiteEtica()),
                        Boolean.TRUE.equals(request.requerCluster()),
                        request.inicio(),
                        request.prazoEsperadoDias(),
                        request.idBloco(),
                        request.posicao()));
        return ResponseEntity.created(URI.create("/api/thesisflow/projetos/%s/capitulos/%s".formatted(id, output.id())))
                .body(CapituloPesquisaResponse.from(output));
    }

    @GetMapping("/{id}/capitulos")
    public ResponseEntity<List<CapituloPesquisaResponse>> listarCapitulos(@PathVariable UUID id) {
        return ResponseEntity.ok(service.listarCapitulos(id).stream()
                .map(CapituloPesquisaResponse::from)
                .toList());
    }

    @GetMapping("/{id}/capitulos/{capituloId}")
    public ResponseEntity<CapituloPesquisaResponse> buscarCapituloPorId(
            @PathVariable UUID id, @PathVariable UUID capituloId) {
        return ResponseEntity.ok(CapituloPesquisaResponse.from(service.buscarCapituloPorId(id, capituloId)));
    }

    @PostMapping("/{id}/dependencias")
    public ResponseEntity<DependenciaPesquisaResponse> criarDependencia(
            @PathVariable UUID id, @RequestBody @Valid DependenciaPesquisaRequest request) {
        DependenciaPesquisaOutput output = service.criarDependencia(
                id,
                new DependenciaPesquisaInput(
                        request.idPredecessora(), request.idSucessora(), request.tipo(), request.obrigatoria()));
        return ResponseEntity.created(
                        URI.create("/api/thesisflow/projetos/%s/dependencias/%s".formatted(id, output.id())))
                .body(DependenciaPesquisaResponse.from(output));
    }

    @GetMapping("/{id}/dependencias")
    public ResponseEntity<List<DependenciaPesquisaResponse>> listarDependencias(@PathVariable UUID id) {
        return ResponseEntity.ok(service.listarDependencias(id).stream()
                .map(DependenciaPesquisaResponse::from)
                .toList());
    }
}
