package br.com.concordia.apps.concordia.infra.configs.ia;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(ConcordiaIaProperties.class)
public class IaConfig {

    @Bean
    public RestClient iaRestClient(ConcordiaIaProperties properties) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(properties.timeoutSeconds()));

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(properties.getResolvedBaseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

        if (properties.isConfigured()) {
            builder.defaultHeader(
                    HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey().trim());
            builder.defaultHeader("HTTP-Referer", "https://concordia.app");
            builder.defaultHeader("X-Title", "Concordia");
        }

        return builder.build();
    }
}
