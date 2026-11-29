package br.com.concordia.apps.concordia.infra.configs;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Ponto de entrada da aplicação Concordia no runtime. Só é processada quando {@code chronos.aplicacao=concordia}
 * (variável {@code CHRONOS_APLICACAO}); caso contrário nenhum bean, entidade ou repositório deste módulo é registrado.
 */
@Configuration
@ConditionalOnProperty(prefix = "chronos", name = "aplicacao", havingValue = "concordia")
@ComponentScan(
        basePackages = "br.com.concordia.apps.concordia",
        excludeFilters =
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ConcordiaAplicacaoConfig.class))
@EntityScan(basePackages = "br.com.concordia.apps.concordia")
@EnableJpaRepositories(basePackages = "br.com.concordia.apps.concordia")
public class ConcordiaAplicacaoConfig {}
