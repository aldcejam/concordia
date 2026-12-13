package br.com.concordia.apps.thesisflow.services.projeto;

import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.NaturezaSecao;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

final class ThesisFlowTestData {

    final ProjetoThesisFlow projeto;
    final AgrupamentoThesisFlow bloco;

    ThesisFlowTestData() {
        projeto = new ProjetoThesisFlow("Avaliação de frameworks", "Marina Souza", "Prof. Orientador", "PPgSC");
        ReflectionTestUtils.setField(projeto, "id", UUID.randomUUID());
        bloco = new AgrupamentoThesisFlow(projeto, "Fundamentação", "CAP-1", null, 1000.0, null);
        ReflectionTestUtils.setField(bloco, "id", UUID.randomUUID());
        projeto.adicionarCronograma(bloco, null);
    }

    AtividadeThesisFlow textual(String codigo, NaturezaSecao natureza, double meta, double posicao) {
        return secao(codigo, TipoSecaoPesquisa.TEXTUAL, natureza, meta, null, null, false, false, posicao);
    }

    AtividadeThesisFlow formatacao(String codigo, double meta, double posicao) {
        return secao(codigo, TipoSecaoPesquisa.FORMATACAO, null, meta, null, null, false, false, posicao);
    }

    AtividadeThesisFlow empirica(
            String codigo, double meta, String unidade, Double peso, boolean comite, boolean cluster, double posicao) {
        return secao(codigo, TipoSecaoPesquisa.EMPIRICA, null, meta, unidade, peso, comite, cluster, posicao);
    }

    AtividadeThesisFlow secao(
            String codigo,
            TipoSecaoPesquisa tipo,
            NaturezaSecao natureza,
            double meta,
            String unidade,
            Double peso,
            boolean comite,
            boolean cluster,
            double posicao) {
        AtividadeThesisFlow secao = new AtividadeThesisFlow(
                projeto,
                codigo,
                "Seção " + codigo,
                null,
                bloco,
                posicao,
                null,
                null,
                tipo,
                natureza,
                BigDecimal.valueOf(meta),
                unidade,
                peso == null ? null : BigDecimal.valueOf(peso),
                comite,
                cluster);
        ReflectionTestUtils.setField(secao, "id", UUID.randomUUID());
        projeto.adicionarCronograma(secao, bloco);
        return secao;
    }
}
