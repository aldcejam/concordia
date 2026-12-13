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
    private static final String PACOTE_THESISFLOW = "br.com.concordia.apps.thesisflow.";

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

    private static void sobeSoAAplicacao(String aplicacao, String pacote, String projeto, String... outros) {
        try (ConfigurableApplicationContext ctx = subir(aplicacao)) {
            assertThat(pacotesDosBeans(ctx)).anyMatch(n -> n.startsWith(pacote));
            assertThat(entidades(ctx)).contains(pacote + "entities.hierarquia." + projeto);
            for (String outro : outros) {
                assertThat(pacotesDosBeans(ctx)).noneMatch(n -> n.startsWith(outro));
                assertThat(entidades(ctx)).noneMatch(n -> n.startsWith(outro));
            }
        }
    }

    @Test
    void concordiaNaoInstanciaNadaDasOutras() {
        sobeSoAAplicacao("concordia", PACOTE_CONCORDIA, "ProjetoObra", PACOTE_DEVFLOW, PACOTE_THESISFLOW);
    }

    @Test
    void devflowNaoInstanciaNadaDasOutras() {
        sobeSoAAplicacao("devflow", PACOTE_DEVFLOW, "ProjetoDevFlow", PACOTE_CONCORDIA, PACOTE_THESISFLOW);
    }

    @Test
    void thesisflowNaoInstanciaNadaDasOutras() {
        sobeSoAAplicacao("thesisflow", PACOTE_THESISFLOW, "ProjetoThesisFlow", PACOTE_CONCORDIA, PACOTE_DEVFLOW);
    }

    @Test
    void aplicacaoDesconhecidaImpedeASubida() {
        assertThatThrownBy(() -> subir("outra"))
                .rootCause()
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CHRONOS_APLICACAO");
    }
}
