package br.com.concordia.apps.concordia.services.obra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.concordia.apps.concordia.services.hot.importacao.dtos.EapCsv;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.PlanilhaOrcamento;
import br.com.concordia.apps.concordia.services.obra.dtos.ArquivoImportacao;
import java.io.ByteArrayInputStream;
import java.util.List;
import org.junit.jupiter.api.Test;

/** O contexto do Strategy escolhe o parser pela extensão do arquivo, sem saber quais formatos existem. */
class LeitorArquivoImportacaoTest {
    private static final PlanilhaOrcamento PLANILHA =
            new PlanilhaOrcamento("Analítica", "Obra", null, List.of(), List.of(), List.of());
    private static final EapCsv EAP = new EapCsv(List.of());

    private final LeitorArquivoImportacao leitor = new LeitorArquivoImportacao(List.of(
            new ParserFake(List.of(".xlsx", ".xls"), conteudo -> PLANILHA),
            new ParserFake(List.of(".csv"), conteudo -> EAP)));

    private static ArquivoImportacao arquivo(String nome) {
        return new ArquivoImportacao(nome, 1, new ByteArrayInputStream(new byte[] {1}));
    }

    @Test
    void escolheOParserPelaExtensaoSemDiferenciarMaiusculas() {
        assertThat(leitor.ler(arquivo("orcamento.xlsx"))).isSameAs(PLANILHA);
        assertThat(leitor.ler(arquivo("ORCAMENTO.XLS"))).isSameAs(PLANILHA);
        assertThat(leitor.ler(arquivo("eap.Csv"))).isSameAs(EAP);
    }

    @Test
    void recusaFormatoSemParserListandoOsAceitos() {
        assertThatThrownBy(() -> leitor.ler(arquivo("orcamento.pdf")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Formato de arquivo não suportado: envie um arquivo .xlsx, .xls ou .csv.");
    }
}
