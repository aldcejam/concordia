package br.com.concordia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.EntityType;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Sobe o runtime real com {@code CHRONOS_APLICACAO} em cada valor e confere que nada da outra aplicação é
 * instanciado: nenhum bean do pacote dela e nenhuma entidade dela no modelo JPA. Pulado quando não há Docker.
 */
@Testcontainers(disabledWithoutDocker = true)
class SelecaoAplicacaoChronosTest {

    private static final String PACOTE_CONCORDIA = "br.com.concordia.apps.concordia.";
    private static final String PACOTE_DEVFLOW = "br.com.concordia.apps.devflow.";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    private static ConfigurableApplicationContext subir(String aplicacao) {
        return new SpringApplicationBuilder(ConcordiaApiApplication.class)
                .run(
                        "--chronos.aplicacao=" + aplicacao,
                        "--spring.profiles.active=dev",
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.jpa.hibernate.ddl-auto=create-drop",
                        "--spring.jpa.show-sql=false",
                        "--server.port=0");
    }

    private static List<String> pacotesDosBeans(ConfigurableApplicationContext ctx) {
        return List.of(ctx.getBeanDefinitionNames()).stream()
                .map(ctx::getType)
                .filter(Objects::nonNull)
                .map(Class::getName)
                .toList();
    }

    private static List<String> entidades(ConfigurableApplicationContext ctx) {
        return ctx.getBean(EntityManagerFactory.class).getMetamodel().getEntities().stream()
                .map(EntityType::getJavaType)
                .map(Class::getName)
                .toList();
    }

    @Test
    void concordiaNaoInstanciaNadaDoDevFlow() {
        try (ConfigurableApplicationContext ctx = subir("concordia")) {
            assertThat(pacotesDosBeans(ctx))
                    .anyMatch(n -> n.startsWith(PACOTE_CONCORDIA))
                    .noneMatch(n -> n.startsWith(PACOTE_DEVFLOW));
            assertThat(entidades(ctx))
                    .contains(PACOTE_CONCORDIA + "entities.hierarquia.ProjetoObra")
                    .noneMatch(n -> n.startsWith(PACOTE_DEVFLOW));
        }
    }

    @Test
    void devflowNaoInstanciaNadaDoConcordia() {
        try (ConfigurableApplicationContext ctx = subir("devflow")) {
            assertThat(pacotesDosBeans(ctx))
                    .anyMatch(n -> n.startsWith(PACOTE_DEVFLOW))
                    .noneMatch(n -> n.startsWith(PACOTE_CONCORDIA));
            assertThat(entidades(ctx))
                    .contains(PACOTE_DEVFLOW + "entities.hierarquia.ProjetoDevFlow")
                    .noneMatch(n -> n.startsWith(PACOTE_CONCORDIA));
        }
    }

    @Test
    void aplicacaoDesconhecidaImpedeASubida() {
        assertThatThrownBy(() -> subir("outra"))
                .rootCause()
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CHRONOS_APLICACAO");
    }
}
