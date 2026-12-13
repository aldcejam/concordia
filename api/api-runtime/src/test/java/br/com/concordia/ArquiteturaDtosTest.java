package br.com.concordia;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Garante que cada categoria de DTO fica no seu lugar nos 5 módulos, no padrão do chronos-framework:
 * <ul>
 *   <li>HTTP ({@code *Request}/{@code *Response}): {@code infra/controllers/<contexto>/http};</li>
 *   <li>entradas ({@code *Input}) e saídas ({@code *Output}) de serviço ou porta: uma pasta {@code dtos/};</li>
 *   <li>nenhuma pasta {@code comandos/} ou {@code visoes/}, que eram o padrão anterior.</li>
 * </ul>
 */
class ArquiteturaDtosTest {

    private static final List<Path> RAIZES = List.of(
            Path.of("..", "chronos-framework", "src", "main", "java", "br", "com"),
            Path.of("..", "app-concordia", "src", "main", "java", "br", "com", "concordia"),
            Path.of("..", "app-devflow", "src", "main", "java", "br", "com", "concordia"),
            Path.of("..", "app-thesisflow", "src", "main", "java", "br", "com", "concordia"),
            Path.of("src", "main", "java", "br", "com", "concordia"));

    private record ArquivoJava(Path raiz, Path arquivo) {
        String nome() {
            return arquivo.getFileName().toString().replace(".java", "");
        }

        String pasta() {
            Path parent = arquivo.getParent();
            return parent.equals(raiz) ? "" : raiz.relativize(parent).toString().replace('\\', '/');
        }
    }

    private static List<ArquivoJava> arquivosJava() throws IOException {
        List<ArquivoJava> resultado = new ArrayList<>();
        for (Path raiz : RAIZES) {
            assertThat(raiz).exists();
            try (Stream<Path> paths = Files.walk(raiz)) {
                paths.filter(p -> p.toString().endsWith(".java")).forEach(p -> resultado.add(new ArquivoJava(raiz, p)));
            }
        }
        return resultado;
    }

    private static boolean dentroDe(String pasta, String segmento) {
        return ("/" + pasta + "/").contains("/" + segmento + "/");
    }

    @Test
    void naoExistemPastasComandosOuVisoes() throws IOException {
        assertThat(arquivosJava())
                .as("Entradas e saídas ficam em dtos/; comandos/ e visoes/ não são mais usados")
                .noneMatch(a -> dentroDe(a.pasta(), "comandos") || dentroDe(a.pasta(), "visoes"));
    }

    @Test
    void requestEResponseSoNaFronteiraHttp() throws IOException {
        for (ArquivoJava a : arquivosJava()) {
            String nome = a.nome(), pasta = a.pasta();
            boolean ehHttp = pasta.matches(".*/infra/controllers/[^/]+/http");
            boolean sufixoHttp = nome.endsWith("Request") || nome.endsWith("Response");
            if (ehHttp) {
                assertThat(sufixoHttp)
                        .as("%s em http/ deve terminar em Request ou Response", a.arquivo())
                        .isTrue();
            } else if (dentroDe(pasta, "services") || dentroDe(pasta, "entities") || dentroDe(pasta, "port")) {
                assertThat(sufixoHttp)
                        .as("%s: DTO HTTP não pode ficar em services/, entities/ ou port/", a.arquivo())
                        .isFalse();
            }
        }
    }

    @Test
    void inputEOutputEmDtos() throws IOException {
        for (ArquivoJava a : arquivosJava()) {
            String nome = a.nome(), pasta = a.pasta();
            if (nome.endsWith("Input") || nome.endsWith("Output")) {
                assertThat(pasta)
                        .as("%s deve ficar numa pasta dtos/", a.arquivo())
                        .endsWith("/dtos");
            }
        }
    }
}
