package br.com.concordia.apps.thesisflow.infra.controllers.projeto;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.AplicarAdiantamentoTccRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.ApontamentoPesquisaRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.AtrasoPesquisaRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.BlocoPesquisaRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.BlocoPesquisaResponse;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.CapituloPesquisaRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.CapituloPesquisaResponse;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.DependenciaPesquisaRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.DependenciaPesquisaResponse;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.EstruturaTccJsonImportacaoRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.ImportacaoTccResponse;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.ProjetoPesquisaRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.ProjetoPesquisaResponse;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.ReprogramacaoTccResponse;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.SumarioMarkdownImportacaoRequest;
import br.com.concordia.apps.thesisflow.infra.controllers.projeto.http.ValidacaoOrientadorRequest;
import br.com.concordia.apps.thesisflow.services.hot.medicao.GerenciadorMedicoesThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.VerificadorAtrasosThesisFlow;
import br.com.concordia.apps.thesisflow.services.projeto.ProjetoPesquisaService;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.AtrasoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.BlocoPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.DependenciaPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ImportacaoTccOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaOutput;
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

@RestController
@RequestMapping("/api/thesisflow/projetos")
@Tag(name = "ThesisFlow", description = "Monografias, TCC e projetos de pesquisa sobre o ChronosFramework")
public class ProjetoPesquisaController {

    private final ProjetoPesquisaService service;
    private final GerenciadorMedicoesThesisFlow gerenciadorMedicoes;
    private final VerificadorAtrasosThesisFlow verificadorAtrasos;

    public ProjetoPesquisaController(
            ProjetoPesquisaService service,
            GerenciadorMedicoesThesisFlow gerenciadorMedicoes,
            VerificadorAtrasosThesisFlow verificadorAtrasos) {
        this.service = service;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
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
        gerenciadorMedicoes.registrarMedicao(
                id,
                capituloId,
                new MedicaoInput(
                        null,
                        request.quantidadeExecutada(),
                        request.observacao(),
                        request.motivoAtraso(),
                        request.diasAtraso()));
        return ResponseEntity.ok(CapituloPesquisaResponse.from(service.buscarCapituloPorId(id, capituloId)));
    }

    @PatchMapping("/{id}/capitulos/{capituloId}/validacao")
    public ResponseEntity<CapituloPesquisaResponse> validarPaginas(
            @PathVariable UUID id,
            @PathVariable UUID capituloId,
            @RequestBody @Valid ValidacaoOrientadorRequest request) {
        gerenciadorMedicoes.validarPaginas(id, capituloId, request.paginasValidadas(), request.observacao());
        return ResponseEntity.ok(CapituloPesquisaResponse.from(service.buscarCapituloPorId(id, capituloId)));
    }

    @PostMapping("/{id}/analise-atraso")
    public ResponseEntity<ReprogramacaoTccResponse> analisarAtraso(
            @PathVariable UUID id, @RequestBody @Valid AtrasoPesquisaRequest request) {
        PlanoReprogramacao plano = verificadorAtrasos.analisarAtraso(
                id, new AtrasoPesquisaInput(request.capituloId(), request.motivo(), request.diasAtraso()));
        return ResponseEntity.ok(ReprogramacaoTccResponse.from(plano));
    }

    @PostMapping("/{id}/aplicar-adiantamento")
    public ResponseEntity<List<CapituloPesquisaResponse>> aplicarAdiantamento(
            @PathVariable UUID id, @RequestBody @Valid AplicarAdiantamentoTccRequest request) {
        verificadorAtrasos.aplicarAdiantamento(id, request.capituloAtrasadoId(), request.capituloAdiantadoId());
        return ResponseEntity.ok(service.listarCapitulos(id).stream()
                .map(CapituloPesquisaResponse::from)
                .toList());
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
}
