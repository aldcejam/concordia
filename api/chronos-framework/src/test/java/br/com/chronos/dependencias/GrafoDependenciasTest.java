package br.com.chronos.dependencias;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias;
import br.com.chronos.entities.dependencia.valueobjects.GrafoDependencias.Aresta;
import br.com.chronos.services.frozen.dependencias.RegraLiberacao;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GrafoDependenciasTest {
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID();
    private final UUID d = UUID.randomUUID();

    @Test
    void detectaCicloIndiretoEDevolveOCaminho() {
        GrafoDependencias grafo = new GrafoDependencias(List.of(new Aresta(a, b), new Aresta(b, c)));

        assertThat(grafo.detectarCicloAoAdicionar(c, a)).contains(List.of(c, a, b, c));
    }

    @Test
    void detectaCicloDireto() {
        GrafoDependencias grafo = new GrafoDependencias(List.of(new Aresta(a, b)));

        assertThat(grafo.detectarCicloAoAdicionar(b, a)).contains(List.of(b, a, b));
    }

    @Test
    void aceitaVinculosParalelosSemCiclo() {
        GrafoDependencias grafo = new GrafoDependencias(List.of(new Aresta(a, b), new Aresta(a, c), new Aresta(b, d)));

        assertThat(grafo.detectarCicloAoAdicionar(c, d)).isEmpty();
        assertThat(grafo.detectarCicloAoAdicionar(a, d)).isEmpty();
    }

    @Test
    void listaDescendentesDiretosEIndiretos() {
        GrafoDependencias grafo = new GrafoDependencias(List.of(new Aresta(a, b), new Aresta(b, c), new Aresta(d, c)));

        assertThat(grafo.buscarDescendentes(a)).containsExactlyInAnyOrder(b, c);
        assertThat(grafo.buscarDescendentes(c)).isEmpty();
    }

    @Test
    void regraDeLiberacaoPorTipo() {
        assertThat(RegraLiberacao.estaSatisfeita(TipoDependencia.FI, new BigDecimal("99.9")))
                .isFalse();
        assertThat(RegraLiberacao.estaSatisfeita(TipoDependencia.FI, new BigDecimal("100")))
                .isTrue();
        assertThat(RegraLiberacao.estaSatisfeita(TipoDependencia.II, BigDecimal.ZERO))
                .isFalse();
        assertThat(RegraLiberacao.estaSatisfeita(TipoDependencia.II, BigDecimal.ONE))
                .isTrue();
        assertThat(RegraLiberacao.estaSatisfeita(TipoDependencia.FF, null)).isTrue();
    }
}
