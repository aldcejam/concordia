package br.com.concordia.apps.thesisflow.infra.configs;

import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.port.IProjetoPesquisaRepository;
import br.com.concordia.apps.thesisflow.services.hot.criacao.FabricaCronogramaThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.medicao.GerenciadorMedicoesThesisFlow;
import br.com.concordia.apps.thesisflow.services.hot.medicao.RegraMetaPaginas;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.RecomendacaoFrenteTeorica;
import br.com.concordia.apps.thesisflow.services.hot.reprogramacao.VerificadorAtrasosThesisFlow;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ThesisFlowChronosConfig {

    @Bean
    public IRegraCalculoProgresso<AtividadeThesisFlow> regraProgressoThesisFlow() {
        return new RegraMetaPaginas();
    }

    @Bean
    public IRegraRecomendacaoAdiantamento<AtividadeThesisFlow> regraRecomendacaoThesisFlow() {
        return new RecomendacaoFrenteTeorica();
    }

    @Bean
    public GerenciadorMedicoesThesisFlow gerenciadorMedicoesThesisFlow(
            IRegraCalculoProgresso<AtividadeThesisFlow> regraProgresso,
            GerenciadorDependencias gerenciadorDependencias,
            IProjetoPesquisaRepository repository,
            PlatformTransactionManager transactionManager) {
        return new GerenciadorMedicoesThesisFlow(
                regraProgresso, gerenciadorDependencias, repository, new TransactionTemplate(transactionManager));
    }

    @Bean
    public VerificadorAtrasosThesisFlow verificadorAtrasosThesisFlow(
            IRegraRecomendacaoAdiantamento<AtividadeThesisFlow> regraRecomendacao,
            GerenciadorDependencias gerenciadorDependencias,
            IProjetoPesquisaRepository repository,
            PlatformTransactionManager transactionManager) {
        return new VerificadorAtrasosThesisFlow(
                regraRecomendacao, gerenciadorDependencias, repository, new TransactionTemplate(transactionManager));
    }

    @Bean
    public FabricaCronogramaThesisFlow fabricaCronogramaThesisFlow() {
        return new FabricaCronogramaThesisFlow();
    }

    @Bean
    public GerenciadorCronograma<
                    ProjetoThesisFlow,
                    AgrupamentoThesisFlow,
                    AtividadeThesisFlow,
                    ProjetoPesquisaInput,
                    CapituloPesquisaInput>
            gerenciadorCronogramaThesisFlow(
                    FabricaCronogramaThesisFlow fabrica,
                    IProjetoPesquisaRepository repository,
                    IDependenciaRepository dependenciaRepository) {
        return new GerenciadorCronograma<>(fabrica, repository, dependenciaRepository);
    }
}
