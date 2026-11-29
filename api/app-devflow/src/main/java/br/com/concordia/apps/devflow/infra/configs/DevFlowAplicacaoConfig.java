package br.com.concordia.apps.devflow.infra.configs;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Ponto de entrada da aplicação DevFlow no runtime. Só é processada quando {@code chronos.aplicacao=devflow}
 * (variável {@code CHRONOS_APLICACAO}); caso contrário nenhum bean, entidade ou repositório deste módulo é registrado.
 */
@Configuration
@ConditionalOnProperty(prefix = "chronos", name = "aplicacao", havingValue = "devflow")
@ComponentScan(
        basePackages = "br.com.concordia.apps.devflow",
        excludeFilters =
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DevFlowAplicacaoConfig.class))
@EntityScan(basePackages = "br.com.concordia.apps.devflow")
@EnableJpaRepositories(basePackages = "br.com.concordia.apps.devflow")
public class DevFlowAplicacaoConfig {}
