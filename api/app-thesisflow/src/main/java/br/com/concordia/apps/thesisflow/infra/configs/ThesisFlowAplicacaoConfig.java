package br.com.concordia.apps.thesisflow.infra.configs;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ConditionalOnProperty(prefix = "chronos", name = "aplicacao", havingValue = "thesisflow")
@ComponentScan(
        basePackages = "br.com.concordia.apps.thesisflow",
        excludeFilters =
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ThesisFlowAplicacaoConfig.class))
@EntityScan(basePackages = "br.com.concordia.apps.thesisflow")
@EnableJpaRepositories(basePackages = "br.com.concordia.apps.thesisflow")
public class ThesisFlowAplicacaoConfig {}
