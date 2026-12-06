package br.com.concordia.apps.devflow.infra.controllers.projeto;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.AplicarAdiantamentoRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.ApontamentoHorasRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.AtrasoSprintRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.BacklogImportacaoRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.CriteriosAceiteRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.DependenciaBacklogRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.DependenciaBacklogResponse;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.EpicoRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.EpicoResponse;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.ImportacaoBacklogResponse;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.ProjetoSoftwareRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.ProjetoSoftwareResponse;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.ReprogramacaoSprintResponse;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.UserStoryRequest;
import br.com.concordia.apps.devflow.infra.controllers.projeto.http.UserStoryResponse;
import br.com.concordia.apps.devflow.services.hot.medicao.GerenciadorMedicoesDevFlow;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.VerificadorAtrasosDevFlow;
import br.com.concordia.apps.devflow.services.projeto.ProjetoSoftwareService;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.DependenciaBacklogOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.EpicoOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ImportacaoBacklogOutput;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** DevFlow: segunda aplicação do ChronosFramework, para backlog e sprints de software. */
@RestController
@RequestMapping("/api/devflow/projetos")
@Tag(name = "DevFlow", description = "Projetos de software, backlog e sprints sobre o ChronosFramework")
public class ProjetoSoftwareController {

    private final ProjetoSoftwareService service;
    private final GerenciadorMedicoesDevFlow gerenciadorMedicoes;
    private final VerificadorAtrasosDevFlow verificadorAtrasos;

    public ProjetoSoftwareController(
            ProjetoSoftwareService service,
            GerenciadorMedicoesDevFlow gerenciadorMedicoes,
            VerificadorAtrasosDevFlow verificadorAtrasos) {
        this.service = service;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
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
    public ResponseEntity<ProjetoSoftwareResponse> consultar(@PathVariable UUID id) {
        return ResponseEntity.ok(ProjetoSoftwareResponse.from(service.consultar(id)));
    }

    @PostMapping("/importacoes")
    public ResponseEntity<ImportacaoBacklogResponse> importar(@RequestBody @Valid BacklogImportacaoRequest request) {
        ImportacaoBacklogOutput output = service.importarBacklog(request.toModelo());
        return ResponseEntity.created(URI.create("/api/devflow/projetos/" + output.projetoId()))
                .body(ImportacaoBacklogResponse.from(output));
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
    public ResponseEntity<UserStoryResponse> consultarItem(@PathVariable UUID id, @PathVariable UUID itemId) {
        return ResponseEntity.ok(UserStoryResponse.from(service.consultarItem(id, itemId)));
    }

    @PatchMapping("/{id}/itens/{itemId}/criterios")
    public ResponseEntity<UserStoryResponse> atualizarCriterios(
            @PathVariable UUID id, @PathVariable UUID itemId, @RequestBody @Valid CriteriosAceiteRequest request) {
        return ResponseEntity.ok(UserStoryResponse.from(service.atualizarCriterios(id, itemId, request.atendidos())));
    }

    /** Registra horas pelo Template Method do núcleo; o percentual é calculado pela RegraStoryPoints (PV2). */
    @PostMapping("/{id}/itens/{itemId}/apontamentos")
    public ResponseEntity<UserStoryResponse> apontarHoras(
            @PathVariable UUID id, @PathVariable UUID itemId, @RequestBody @Valid ApontamentoHorasRequest request) {
        gerenciadorMedicoes.registrarMedicao(
                id,
                itemId,
                new MedicaoInput(
                        null,
                        request.horasConsumidas(),
                        request.observacao(),
                        request.motivoAtraso(),
                        request.diasAtraso()));
        return ResponseEntity.ok(UserStoryResponse.from(service.consultarItem(id, itemId)));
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

    @PostMapping("/{id}/analise-atraso")
    public ResponseEntity<ReprogramacaoSprintResponse> analisarAtraso(
            @PathVariable UUID id, @RequestBody @Valid AtrasoSprintRequest request) {
        PlanoReprogramacao plano = verificadorAtrasos.analisarAtraso(
                id, new AtrasoSprintInput(request.itemId(), request.motivo(), request.diasAtraso()));
        return ResponseEntity.ok(ReprogramacaoSprintResponse.from(plano));
    }

    @PostMapping("/{id}/aplicar-adiantamento")
    public ResponseEntity<List<UserStoryResponse>> aplicarAdiantamento(
            @PathVariable UUID id, @RequestBody @Valid AplicarAdiantamentoRequest request) {
        verificadorAtrasos.aplicarAdiantamento(id, request.itemAtrasadoId(), request.itemAdiantadoId());
        return ResponseEntity.ok(
                service.listarItens(id).stream().map(UserStoryResponse::from).toList());
    }
}
