package br.com.concordia.apps.devflow.controllers.projeto;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.devflow.controllers.projeto.http.AplicarAdiantamentoRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.ApontamentoHorasRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.AtrasoSprintRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.BacklogImportacaoRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.CriteriosAceiteRequest;
import br.com.concordia.apps.devflow.controllers.projeto.http.ImportacaoBacklogResponse;
import br.com.concordia.apps.devflow.controllers.projeto.http.ReprogramacaoSprintResponse;
import br.com.concordia.apps.devflow.controllers.projeto.http.UserStoryResponse;
import br.com.concordia.apps.devflow.services.projeto.ProjetoSoftwareService;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ImportacaoBacklogOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryOutput;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de importação de backlog, apontamento de sprint e reprogramação do DevFlow. */
@RestController
@RequestMapping("/api/devflow/projetos")
@Tag(name = "DevFlow", description = "Importação de backlog, execução de sprints e reprogramação")
public class ProjetoSoftwareController {

    private final ProjetoSoftwareService service;

    public ProjetoSoftwareController(ProjetoSoftwareService service) {
        this.service = service;
    }

    @PostMapping("/importacoes")
    public ResponseEntity<ImportacaoBacklogResponse> importar(@RequestBody @Valid BacklogImportacaoRequest request) {
        ImportacaoBacklogOutput output = service.importarBacklog(request.toModelo());
        return ResponseEntity.created(URI.create("/api/devflow/projetos/" + output.projetoId()))
                .body(ImportacaoBacklogResponse.from(output));
    }

    @PostMapping("/{id}/itens/{itemId}/apontamentos")
    public ResponseEntity<UserStoryResponse> apontarHoras(
            @PathVariable UUID id, @PathVariable UUID itemId, @RequestBody @Valid ApontamentoHorasRequest request) {
        UserStoryOutput output = service.apontarHoras(
                id,
                itemId,
                new MedicaoInput(
                        null,
                        request.horasConsumidas(),
                        request.observacao(),
                        request.motivoAtraso(),
                        request.diasAtraso()));
        return ResponseEntity.ok(UserStoryResponse.from(output));
    }

    @PostMapping("/{id}/analise-atraso")
    public ResponseEntity<ReprogramacaoSprintResponse> analisarAtraso(
            @PathVariable UUID id, @RequestBody @Valid AtrasoSprintRequest request) {
        PlanoReprogramacao plano = service.analisarAtraso(
                id, new AtrasoSprintInput(request.itemId(), request.motivo(), request.diasAtraso()));
        return ResponseEntity.ok(ReprogramacaoSprintResponse.from(plano));
    }

    @PostMapping("/{id}/aplicar-adiantamento")
    public ResponseEntity<List<UserStoryResponse>> aplicarAdiantamento(
            @PathVariable UUID id, @RequestBody @Valid AplicarAdiantamentoRequest request) {
        List<UserStoryOutput> itens =
                service.aplicarAdiantamento(id, request.itemAtrasadoId(), request.itemAdiantadoId());
        return ResponseEntity.ok(itens.stream().map(UserStoryResponse::from).toList());
    }

    @PatchMapping("/{id}/itens/{itemId}/criterios")
    public ResponseEntity<UserStoryResponse> atualizarCriterios(
            @PathVariable UUID id, @PathVariable UUID itemId, @RequestBody @Valid CriteriosAceiteRequest request) {
        return ResponseEntity.ok(UserStoryResponse.from(service.atualizarCriterios(id, itemId, request.atendidos())));
    }
}
