package br.com.concordia;

import br.com.concordia.apps.concordia.infra.configs.ConcordiaAplicacaoConfig;
import br.com.concordia.apps.devflow.infra.configs.DevFlowAplicacaoConfig;
import br.com.concordia.apps.thesisflow.infra.configs.ThesisFlowAplicacaoConfig;
import jakarta.annotation.PostConstruct;
import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Runtime único para as aplicações do ChronosFramework. Escaneia só o framework ({@code br.com.chronos}) e o código
 * compartilhado ({@code br.com.concordia.shared}); a aplicação ativa entra pela configuração condicional importada
 * abaixo, escolhida pela variável {@code CHRONOS_APLICACAO} ({@code concordia}, {@code devflow} ou {@code thesisflow}).
 */
@SpringBootApplication(scanBasePackages = {"br.com.concordia.shared", "br.com.chronos"})
@EntityScan(basePackages = "br.com.chronos")
@EnableJpaRepositories(basePackages = "br.com.chronos")
@Import({ConcordiaAplicacaoConfig.class, DevFlowAplicacaoConfig.class, ThesisFlowAplicacaoConfig.class})
public class ConcordiaApiApplication {

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    static void main(String[] args) {
        SpringApplication.run(ConcordiaApiApplication.class, args);
    }
}
