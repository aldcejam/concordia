package br.com.concordia.apps.concordia.infra.configs;

import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.medicao.IRegraCalculoProgresso;
import br.com.chronos.services.hot.reprogramacao.IRegraRecomendacaoAdiantamento;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IIaReprogramacaoClient;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.criacao.FabricaCronogramaObra;
import br.com.concordia.apps.concordia.services.hot.medicao.GerenciadorMedicoesObra;
import br.com.concordia.apps.concordia.services.hot.medicao.RegraFinanceiraObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.RecomendacaoCanteiroObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Singleton (escopo Spring): instanciação do ChronosFramework para o Concordia (obras civis): hot spots e gerenciadores
 * tipados para ProjetoObra/AtividadeObra. Os beans frozen compartilhados ficam em ChronosFrameworkConfig.
 */
@Configuration
public class ConcordiaChronosConfig {

    @Bean
    public IRegraCalculoProgresso<AtividadeObra> regraProgresso() {
        return new RegraFinanceiraObra();
    }

    @Bean
    public IRegraRecomendacaoAdiantamento<AtividadeObra> regraRecomendacao(IIaReprogramacaoClient iaClient) {
        return new RecomendacaoCanteiroObra(iaClient);
    }

    @Bean
    public GerenciadorMedicoesObra gerenciadorMedicoes(
            IRegraCalculoProgresso<AtividadeObra> regraProgresso,
            GerenciadorDependencias gerenciadorDependencias,
            IObraRepository obraRepository,
            PlatformTransactionManager transactionManager) {
        return new GerenciadorMedicoesObra(
                regraProgresso, gerenciadorDependencias, obraRepository, new TransactionTemplate(transactionManager));
    }

    @Bean
    public VerificadorAtrasosObra verificadorAtrasos(
            IRegraRecomendacaoAdiantamento<AtividadeObra> regraRecomendacao,
            GerenciadorDependencias gerenciadorDependencias,
            IObraRepository obraRepository,
            PlatformTransactionManager transactionManager) {
        return new VerificadorAtrasosObra(
                regraRecomendacao,
                gerenciadorDependencias,
                obraRepository,
                new TransactionTemplate(transactionManager));
    }

    @Bean
    public FabricaCronogramaObra fabricaCronograma(IEmpresaRepository empresaRepository) {
        return new FabricaCronogramaObra(empresaRepository);
    }

    @Bean
    public GerenciadorCronograma<ProjetoObra, AgrupamentoObra, AtividadeObra, ObraInput, EtapaInput>
            gerenciadorCronograma(
                    FabricaCronogramaObra fabricaCronograma,
                    IObraRepository obraRepository,
                    IDependenciaRepository dependenciaRepository) {
        return new GerenciadorCronograma<>(fabricaCronograma, obraRepository, dependenciaRepository);
    }
}
