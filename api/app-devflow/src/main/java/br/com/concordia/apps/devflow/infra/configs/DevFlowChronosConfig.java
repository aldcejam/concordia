package br.com.concordia.apps.devflow.infra.configs;

import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.hot.criacao.FabricaCronogramaDevFlow;
import br.com.concordia.apps.devflow.services.hot.medicao.GerenciadorMedicoesDevFlow;
import br.com.concordia.apps.devflow.services.hot.medicao.RegraStoryPoints;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.RecomendacaoSprintAgil;
import br.com.concordia.apps.devflow.services.hot.reprogramacao.VerificadorAtrasosDevFlow;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryInput;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Singleton (escopo Spring): instanciação do ChronosFramework para o DevFlow (sprints ágeis). Os nomes dos beans
 * levam o sufixo DevFlow para conviver com os do Concordia; o Spring distingue os hot spots pelo tipo genérico.
 */
@Configuration
public class DevFlowChronosConfig {

    @Bean
    public IRegraCalculoProgresso<AtividadeDevFlow> regraProgressoDevFlow() {
        return new RegraStoryPoints();
    }

    @Bean
    public IRegraRecomendacaoAdiantamento<AtividadeDevFlow> regraRecomendacaoDevFlow() {
        return new RecomendacaoSprintAgil();
    }

    @Bean
    public GerenciadorMedicoesDevFlow gerenciadorMedicoesDevFlow(
            IRegraCalculoProgresso<AtividadeDevFlow> regraProgresso,
            GerenciadorDependencias gerenciadorDependencias,
            IProjetoSoftwareRepository repository,
            PlatformTransactionManager transactionManager) {
        return new GerenciadorMedicoesDevFlow(
                regraProgresso, gerenciadorDependencias, repository, new TransactionTemplate(transactionManager));
    }

    @Bean
    public VerificadorAtrasosDevFlow verificadorAtrasosDevFlow(
            IRegraRecomendacaoAdiantamento<AtividadeDevFlow> regraRecomendacao,
            GerenciadorDependencias gerenciadorDependencias,
            IProjetoSoftwareRepository repository,
            PlatformTransactionManager transactionManager) {
        return new VerificadorAtrasosDevFlow(
                regraRecomendacao, gerenciadorDependencias, repository, new TransactionTemplate(transactionManager));
    }

    @Bean
    public FabricaCronogramaDevFlow fabricaCronogramaDevFlow() {
        return new FabricaCronogramaDevFlow();
    }

    @Bean
    public GerenciadorCronograma<
                    ProjetoDevFlow, AgrupamentoDevFlow, AtividadeDevFlow, ProjetoSoftwareInput, UserStoryInput>
            gerenciadorCronogramaDevFlow(
                    FabricaCronogramaDevFlow fabrica,
                    IProjetoSoftwareRepository repository,
                    IDependenciaRepository dependenciaRepository) {
        return new GerenciadorCronograma<>(fabrica, repository, dependenciaRepository);
    }
}
