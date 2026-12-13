package br.com.concordia;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** As aplicações instanciadas sobre o ChronosFramework não se conhecem: cada uma depende só do núcleo. */
class ArquiteturaAplicacoesTest {

    private record RegraIsolamento(Path raiz, List<String> pacotesProibidos) {}

    private static final Map<String, RegraIsolamento> REGRAS = Map.of(
            "chronos-framework",
            new RegraIsolamento(
                    Path.of("..", "chronos-framework", "src", "main", "java", "br", "com", "chronos"),
                    List.of(
                            "br.com.concordia.apps.concordia.",
                            "br.com.concordia.apps.devflow.",
                            "br.com.concordia.apps.thesisflow.")),
            "app-concordia",
            new RegraIsolamento(
                    Path.of(
                            "..",
                            "app-concordia",
                            "src",
                            "main",
                            "java",
                            "br",
                            "com",
                            "concordia",
                            "apps",
                            "concordia"),
                    List.of("br.com.concordia.apps.devflow.", "br.com.concordia.apps.thesisflow.")),
            "app-devflow",
            new RegraIsolamento(
                    Path.of("..", "app-devflow", "src", "main", "java", "br", "com", "concordia", "apps", "devflow"),
                    List.of("br.com.concordia.apps.concordia.", "br.com.concordia.apps.thesisflow.")),
            "app-thesisflow",
            new RegraIsolamento(
                    Path.of(
                            "..",
                            "app-thesisflow",
                            "src",
                            "main",
                            "java",
                            "br",
                            "com",
                            "concordia",
                            "apps",
                            "thesisflow"),
                    List.of("br.com.concordia.apps.concordia.", "br.com.concordia.apps.devflow.")),
            "api-runtime/shared",
            new RegraIsolamento(
                    Path.of("src", "main", "java", "br", "com", "concordia", "shared"),
                    List.of(
                            "br.com.concordia.apps.concordia.",
                            "br.com.concordia.apps.devflow.",
                            "br.com.concordia.apps.thesisflow.")));

    @Test
    void cadaAplicacaoDependeApenasDoFramework() throws IOException {
        for (Map.Entry<String, ArquiteturaAplicacoesTest.RegraIsolamento> entrada : REGRAS.entrySet()) {
            Path raiz = entrada.getValue().raiz();
            assertThat(raiz).exists();
            try (Stream<Path> paths = Files.walk(raiz)) {
                List<Path> arquivos =
                        paths.filter(p -> p.toString().endsWith(".java")).toList();
                assertThat(arquivos).isNotEmpty();
                for (Path arquivo : arquivos) {
                    String conteudo = Files.readString(arquivo);
                    for (String pacote : entrada.getValue().pacotesProibidos()) {
                        assertThat(conteudo)
                                .as("%s (%s) não pode depender de %s", arquivo, entrada.getKey(), pacote)
                                .doesNotContain(pacote);
                    }
                }
            }
        }
    }
}
