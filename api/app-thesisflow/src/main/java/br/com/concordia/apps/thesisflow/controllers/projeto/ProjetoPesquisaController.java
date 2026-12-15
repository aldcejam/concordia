package br.com.concordia.apps.thesisflow.controllers.projeto;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.AplicarAdiantamentoTccRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.ApontamentoPesquisaRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.AtrasoPesquisaRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.CapituloPesquisaResponse;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.EstruturaTccJsonImportacaoRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.ImportacaoTccResponse;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.ReprogramacaoTccResponse;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.SumarioMarkdownImportacaoRequest;
import br.com.concordia.apps.thesisflow.controllers.projeto.http.ValidacaoOrientadorRequest;
import br.com.concordia.apps.thesisflow.services.projeto.ProjetoPesquisaService;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.AtrasoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ImportacaoTccOutput;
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

/** Endpoints de importação de estrutura, apontamento/validação de avanço e reprogramação do ThesisFlow. */
@RestController
@RequestMapping("/api/thesisflow/projetos")
@Tag(name = "ThesisFlow", description = "Importação de TCC, apontamento de avanço, validação e reprogramação")
public class ProjetoPesquisaController {

    private final ProjetoPesquisaService service;

    public ProjetoPesquisaController(ProjetoPesquisaService service) {
        this.service = service;
    }

    @PostMapping("/importacoes/json")
    public ResponseEntity<ImportacaoTccResponse> importarJson(
            @RequestBody @Valid EstruturaTccJsonImportacaoRequest request) {
        ImportacaoTccOutput output = service.importarJson(request.toModelo());
        return ResponseEntity.created(URI.create("/api/thesisflow/projetos/" + output.projetoId()))
                .body(ImportacaoTccResponse.from(output));
    }

    @PostMapping("/importacoes/markdown")
    public ResponseEntity<ImportacaoTccResponse> importarMarkdown(
            @RequestBody @Valid SumarioMarkdownImportacaoRequest request) {
        ImportacaoTccOutput output = service.importarMarkdown(request.conteudo());
        return ResponseEntity.created(URI.create("/api/thesisflow/projetos/" + output.projetoId()))
                .body(ImportacaoTccResponse.from(output));
    }

    @PostMapping("/{id}/capitulos/{capituloId}/apontamentos")
    public ResponseEntity<CapituloPesquisaResponse> apontarAvanco(
            @PathVariable UUID id,
            @PathVariable UUID capituloId,
            @RequestBody @Valid ApontamentoPesquisaRequest request) {
        CapituloPesquisaOutput output = service.apontarAvanco(
                id,
                capituloId,
                new MedicaoInput(
                        null,
                        request.quantidadeExecutada(),
                        request.observacao(),
                        request.motivoAtraso(),
                        request.diasAtraso()));
        return ResponseEntity.ok(CapituloPesquisaResponse.from(output));
    }

    @PostMapping("/{id}/analise-atraso")
    public ResponseEntity<ReprogramacaoTccResponse> analisarAtraso(
            @PathVariable UUID id, @RequestBody @Valid AtrasoPesquisaRequest request) {
        PlanoReprogramacao plano = service.analisarAtraso(
                id, new AtrasoPesquisaInput(request.capituloId(), request.motivo(), request.diasAtraso()));
        return ResponseEntity.ok(ReprogramacaoTccResponse.from(plano));
    }

    @PostMapping("/{id}/aplicar-adiantamento")
    public ResponseEntity<List<CapituloPesquisaResponse>> aplicarAdiantamento(
            @PathVariable UUID id, @RequestBody @Valid AplicarAdiantamentoTccRequest request) {
        return ResponseEntity.ok(
                service.aplicarAdiantamento(id, request.capituloAtrasadoId(), request.capituloAdiantadoId()).stream()
                        .map(CapituloPesquisaResponse::from)
                        .toList());
    }

    @PatchMapping("/{id}/capitulos/{capituloId}/validacao")
    public ResponseEntity<CapituloPesquisaResponse> validarPaginas(
            @PathVariable UUID id,
            @PathVariable UUID capituloId,
            @RequestBody @Valid ValidacaoOrientadorRequest request) {
        CapituloPesquisaOutput output =
                service.validarPaginas(id, capituloId, request.paginasValidadas(), request.observacao());
        return ResponseEntity.ok(CapituloPesquisaResponse.from(output));
    }
}
