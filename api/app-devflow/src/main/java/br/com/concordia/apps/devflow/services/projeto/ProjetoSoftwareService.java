package br.com.concordia.apps.devflow.services.projeto;

import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.hot.medicao.dtos.MedicaoInput;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.services.hot.importacao.ImportadorBacklogJson;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.hot.medicao.GerenciadorMedicoesDevFlow;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.VerificadorAtrasosDevFlow;
import br.com.concordia.apps.devflow.services.projeto.dtos.AtrasoSprintInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ImportacaoBacklogOutput;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryOutput;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Operações de execução de sprint e importação do DevFlow sobre os templates do ChronosFramework. */
@Service
@Transactional(readOnly = true)
public class ProjetoSoftwareService {

    private final CronogramaSoftwareService cronogramaSoftwareService;
    private final GerenciadorCronograma<
                    ProjetoDevFlow, AgrupamentoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput>
            cronograma;
    private final GerenciadorMedicoesDevFlow gerenciadorMedicoes;
    private final VerificadorAtrasosDevFlow verificadorAtrasos;

    public ProjetoSoftwareService(
            CronogramaSoftwareService cronogramaSoftwareService,
            GerenciadorCronograma<
                            ProjetoDevFlow, AgrupamentoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput>
                    cronograma,
            GerenciadorMedicoesDevFlow gerenciadorMedicoes,
            VerificadorAtrasosDevFlow verificadorAtrasos) {
        this.cronogramaSoftwareService = cronogramaSoftwareService;
        this.cronograma = cronograma;
        this.gerenciadorMedicoes = gerenciadorMedicoes;
        this.verificadorAtrasos = verificadorAtrasos;
    }

    /**
     * Importa um backlog: o ImportadorBacklogJson (hot spot) lê o arquivo e o GerenciadorCronograma grava o projeto e
     * cadastra os vínculos pela regra do cadastro manual. Um ciclo no arquivo desfaz a transação inteira.
     */
    @Transactional
    public ImportacaoBacklogOutput importarBacklog(BacklogImportado backlog) {
        ImportadorBacklogJson importador = new ImportadorBacklogJson(backlog);
        ProjetoDevFlow salvo = cronograma.importar(importador);
        return new ImportacaoBacklogOutput(
                salvo.getId(),
                salvo.getDescricao(),
                importador.getQuantidadeEpicos(),
                importador.getQuantidadeItens(),
                importador.getVinculos().size());
    }

    /**
     * Aponta horas no item pelo template do framework e devolve o item já atualizado. A transação do template (REQUIRED)
     * participa desta, então a leitura final vê o estado em memória da mesma sessão.
     */
    @Transactional
    public UserStoryOutput apontarHoras(UUID projetoId, UUID itemId, MedicaoInput input) {
        gerenciadorMedicoes.registrarMedicao(projetoId, itemId, input);
        return cronogramaSoftwareService.buscarItemPorId(projetoId, itemId);
    }

    @Transactional
    public PlanoReprogramacao analisarAtraso(UUID projetoId, AtrasoSprintInput input) {
        return verificadorAtrasos.analisarAtraso(projetoId, input);
    }

    /** Puxa o item adiantado para logo após o atrasado e devolve o backlog na nova ordem. */
    @Transactional
    public List<UserStoryOutput> aplicarAdiantamento(UUID projetoId, UUID itemAtrasadoId, UUID itemAdiantadoId) {
        verificadorAtrasos.aplicarAdiantamento(projetoId, itemAtrasadoId, itemAdiantadoId);
        return cronogramaSoftwareService.listarItens(projetoId);
    }

    @Transactional
    public UserStoryOutput atualizarCriterios(UUID projetoId, UUID itemId, boolean atendidos) {
        gerenciadorMedicoes.marcarCriterios(projetoId, itemId, atendidos);
        return cronogramaSoftwareService.buscarItemPorId(projetoId, itemId);
    }
}
