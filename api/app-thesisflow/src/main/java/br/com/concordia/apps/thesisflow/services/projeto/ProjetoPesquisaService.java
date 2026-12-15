package br.com.concordia.apps.thesisflow.services.projeto;

import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorEstruturaTcc;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorEstruturaTccJson;
import br.com.concordia.apps.thesisflow.services.hot.importacao.ImportadorSumarioMarkdown;
import br.com.concordia.apps.thesisflow.services.hot.importacao.dtos.EstruturaTccImportada;
import br.com.concordia.apps.thesisflow.services.hot.medicao.GerenciadorMedicoesThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.VerificadorAtrasosThesisFlow;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.AtrasoPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ImportacaoTccOutput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Operações de importação, escrita/validação de páginas e reprogramação de pesquisa do ThesisFlow. */
@Service
@Transactional(readOnly = true)
public class ProjetoPesquisaService {

    private final CronogramaPesquisaService cronogramaPesquisaService;
    private final GerenciadorCronograma<
                    ProjetoThesisFlow,
                    AgrupamentoThesisFlow,
                    AtividadeThesisFlow,
                    ProjetoPesquisaInput,
                    CapituloPesquisaInput>
            cronograma;
    private final GerenciadorMedicoesThesisFlow gerenciadorMedicoes;
    private final VerificadorAtrasosThesisFlow verificadorAtrasos;

    public ProjetoPesquisaService(
            CronogramaPesquisaService cronogramaPesquisaService,
            GerenciadorCronograma<
                            ProjetoThesisFlow,
                            AgrupamentoThesisFlow,
                            AtividadeThesisFlow,
                            ProjetoPesquisaInput,
                            CapituloPesquisaInput>
                    cronograma,
            GerenciadorMedicoesThesisFlow gerenciadorMedicoes,
            VerificadorAtrasosThesisFlow verificadorAtrasos) {
        this.cronogramaPesquisaService = cronogramaPesquisaService;
        this.cronograma = cronograma;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
    }

    @Transactional
    public ImportacaoTccOutput importarJson(EstruturaTccImportada estrutura) {
        return importar(new ImportadorEstruturaTccJson(estrutura));
    }

    @Transactional
    public ImportacaoTccOutput importarMarkdown(String conteudoMarkdown) {
        return importar(new ImportadorSumarioMarkdown(conteudoMarkdown));
    }

    @Transactional
    public CapituloPesquisaOutput apontarAvanco(UUID projetoId, UUID capituloId, MedicaoInput input) {
        gerenciadorMedicoes.registrarMedicao(projetoId, capituloId, input);
        return cronogramaPesquisaService.buscarCapituloPorId(projetoId, capituloId);
    }

    @Transactional
    public PlanoReprogramacao analisarAtraso(UUID projetoId, AtrasoPesquisaInput input) {
        return verificadorAtrasos.analisarAtraso(projetoId, input);
    }

    @Transactional
    public List<CapituloPesquisaOutput> aplicarAdiantamento(
            UUID projetoId, UUID capituloAtrasadoId, UUID capituloAdiantadoId) {
        verificadorAtrasos.aplicarAdiantamento(projetoId, capituloAtrasadoId, capituloAdiantadoId);
        return cronogramaPesquisaService.listarCapitulos(projetoId);
    }

    @Transactional
    public CapituloPesquisaOutput validarPaginas(
            UUID projetoId, UUID capituloId, BigDecimal paginasValidadas, String observacao) {
        gerenciadorMedicoes.validarPaginas(projetoId, capituloId, paginasValidadas, observacao);
        return cronogramaPesquisaService.buscarCapituloPorId(projetoId, capituloId);
    }

    /**
     * O importador (hot spot) lê a estrutura e o GerenciadorCronograma grava o projeto e cadastra os vínculos. Roda
     * dentro da transação de importarJson/importarMarkdown: um ciclo na estrutura desfaz a gravação do projeto.
     */
    private ImportacaoTccOutput importar(ImportadorEstruturaTcc importador) {
        ProjetoThesisFlow salvo = cronograma.importar(importador);
        return new ImportacaoTccOutput(
                salvo.getId(),
                salvo.getDescricao(),
                importador.getQuantidadeBlocos(),
                importador.getQuantidadeSecoes(),
                importador.getVinculos().size());
    }
}
