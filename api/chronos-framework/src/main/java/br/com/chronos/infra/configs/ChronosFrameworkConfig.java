package br.com.chronos.infra.configs;

import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Beans frozen do ChronosFramework, compartilhados por todas as aplicações que o instanciam.
 * Cada aplicação declara na própria config apenas os seus hot spots e os gerenciadores tipados.
 */
@Configuration
public class ChronosFrameworkConfig {

    @Bean
    public GerenciadorDependencias gerenciadorDependencias(IDependenciaRepository dependenciaRepository) {
        return new GerenciadorDependencias(dependenciaRepository);
    }

    @Bean
    public ImportadorCronogramaDirector importadorDirector() {
        return new ImportadorCronogramaDirector();
    }
}
