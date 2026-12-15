package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorEapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorObra;
import br.com.concordia.apps.concordia.services.hot.importacao.ImportadorPlanilhaSinapi;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.EapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.PlanilhaOrcamento;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.hot.medicao.GerenciadorMedicoesObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ResultadoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

/** Operações de importação, medição físico-financeira e reprogramação de obras civis. */
@Service
@Validated
public class ObraService {

    private final CronogramaObraService cronogramaObraService;
    private final GerenciadorCronograma<ProjetoObra, AgrupamentoObra, AtividadeObra, ObraInput, EtapaInput> cronograma;
    private final GerenciadorMedicoesObra gerenciadorMedicoes;
    private final VerificadorAtrasosObra verificadorAtrasos;
    private final LeitorArquivoImportacao leitor;

    public ObraService(
            CronogramaObraService cronogramaObraService,
            GerenciadorCronograma<ProjetoObra, AgrupamentoObra, AtividadeObra, ObraInput, EtapaInput> cronograma,
            GerenciadorMedicoesObra gerenciadorMedicoes,
            VerificadorAtrasosObra verificadorAtrasos,
            LeitorArquivoImportacao leitor) {
        this.cronogramaObraService = cronogramaObraService;
        this.cronograma = cronograma;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
        this.leitor = leitor;
    }

    @Transactional
    public ResultadoImportacao importar(@Valid ArquivoImportacao arquivo, DadosObraImportacao dados) {
        Empresa empresa = cronogramaObraService.obterEmpresa(dados.idEmpresa());
        ImportadorObra importador = importador(arquivo, dados, empresa);
        ResumoImportacao resumo = importador.validar();
        ProjetoObra salva = cronograma.importar(importador);
        return new ResultadoImportacao(salva.getId(), salva.getDescricao(), resumo);
    }

    @Transactional
    public EtapaOutput registrarMedicao(UUID obraId, UUID etapaId, MedicaoInput input) {
        gerenciadorMedicoes.registrarMedicao(obraId, etapaId, input);
        return cronogramaObraService.buscarEtapaPorId(obraId, etapaId);
    }

    @Transactional
    public PlanoReprogramacao analisarAtraso(UUID obraId, SugestaoAtrasoInput input) {
        return verificadorAtrasos.analisarAtraso(obraId, input);
    }

    @Transactional
    public List<EtapaOutput> reordenarEtapa(UUID obraId, UUID etapaAtrasadaId, UUID etapaAdiantadaId) {
        verificadorAtrasos.aplicarAdiantamento(obraId, etapaAtrasadaId, etapaAdiantadaId);
        return cronogramaObraService.listarEtapas(obraId);
    }

    public ResumoImportacao resumir(@Valid ArquivoImportacao arquivo) {
        return importador(arquivo, null, null).validar();
    }

    private ImportadorObra importador(ArquivoImportacao arquivo, DadosObraImportacao dados, Empresa empresa) {
        return switch (leitor.ler(arquivo)) {
            case PlanilhaOrcamento planilha -> new ImportadorPlanilhaSinapi(planilha, dados, empresa);
            case EapCsv eap -> new ImportadorEapCsv(eap.linhas(), dados, empresa);
        };
    }
}
