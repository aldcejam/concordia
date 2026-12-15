package br.com.concordia.apps.concordia.controllers.obra;

import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.concordia.apps.concordia.controllers.obra.dtos.EtapaResponse;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ImportacaoPlanilhaResponse;
import br.com.concordia.apps.concordia.controllers.obra.dtos.MedicaoRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ReordenarEtapaRequest;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ReprogramacaoSimplificadaResponse;
import br.com.concordia.apps.concordia.controllers.obra.dtos.ResumoImportacaoResponse;
import br.com.concordia.apps.concordia.controllers.obra.dtos.SugestaoAtrasoRequest;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.services.obra.ObraService;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ResultadoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/obras")
@Tag(name = "Obras")
public class ObraController {

    private final ObraService service;

    public ObraController(ObraService service) {
        this.service = service;
    }

    @PostMapping(value = "/importacoes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportacaoPlanilhaResponse> importar(
            @RequestPart("arquivo") MultipartFile arquivo,
            @RequestParam(value = "descricao", required = false) String descricao,
            @RequestParam("uf") UnidadeFederativa uf,
            @RequestParam(value = "fusoHorario", defaultValue = "America/Sao_Paulo") String fusoHorario,
            @RequestParam(value = "idEmpresa", required = false) UUID idEmpresa)
            throws IOException {
        DadosObraImportacao dados = new DadosObraImportacao(descricao, uf, zona(fusoHorario), idEmpresa);
        ResultadoImportacao resultado = service.importar(arquivo(arquivo), dados);

        return ResponseEntity.status(HttpStatus.CREATED).body(ImportacaoPlanilhaResponse.from(resultado));
    }

    @PostMapping("/{id}/etapas/{etapaId}/medicoes")
    public ResponseEntity<EtapaResponse> registrarMedicao(
            @PathVariable UUID id, @PathVariable UUID etapaId, @RequestBody @Valid MedicaoRequest request) {
        MedicaoInput input = new MedicaoInput(
                request.percentualExecutado(),
                request.quantidadeExecutada(),
                request.observacao(),
                request.motivoAtraso(),
                request.diasAtraso());

        return ResponseEntity.ok(EtapaResponse.from(service.registrarMedicao(id, etapaId, input)));
    }

    @PostMapping("/{id}/analise-atraso")
    public ResponseEntity<ReprogramacaoSimplificadaResponse> analisarAtraso(
            @PathVariable UUID id, @RequestBody @Valid SugestaoAtrasoRequest request) {
        SugestaoAtrasoInput input = new SugestaoAtrasoInput(request.etapaId(), request.motivo(), request.diasAtraso());

        return ResponseEntity.ok(ReprogramacaoSimplificadaResponse.from(service.analisarAtraso(id, input)));
    }

    @PostMapping("/{id}/reordenar-etapa")
    public ResponseEntity<List<EtapaResponse>> reordenarEtapa(
            @PathVariable UUID id, @RequestBody @Valid ReordenarEtapaRequest request) {
        List<EtapaOutput> etapas = service.reordenarEtapa(id, request.etapaAtrasadaId(), request.etapaAdiantadaId());

        return ResponseEntity.ok(etapas.stream().map(EtapaResponse::from).toList());
    }

    @PostMapping(value = "/importacoes/pre-visualizacao", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumoImportacaoResponse> preVisualizarImportacao(
            @RequestPart("arquivo") MultipartFile arquivo) throws IOException {
        return ResponseEntity.ok(ResumoImportacaoResponse.from(service.resumir(arquivo(arquivo))));
    }

    private static ArquivoImportacao arquivo(MultipartFile arquivo) throws IOException {
        if (arquivo == null || arquivo.isEmpty()) {
            return new ArquivoImportacao(arquivo == null ? null : arquivo.getOriginalFilename(), 0, null);
        }
        return new ArquivoImportacao(arquivo.getOriginalFilename(), arquivo.getSize(), arquivo.getInputStream());
    }

    private static ZoneId zona(String fusoHorario) {
        try {
            return ZoneId.of(fusoHorario);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Fuso horário inválido: %s".formatted(fusoHorario));
        }
    }
}
