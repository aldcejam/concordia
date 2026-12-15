package br.com.concordia.apps.thesisflow.services.hot.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.services.hot.criacao.IFabricaCronograma;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AgrupamentoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.AtividadeThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.ProjetoThesisFlow;
import br.com.concordia.apps.thesisflow.entities.hierarquia.valueobjects.TipoSecaoPesquisa;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.CapituloPesquisaInput;
import br.com.concordia.apps.thesisflow.services.projeto.dtos.ProjetoPesquisaInput;
import jakarta.annotation.Nullable;

public class FabricaCronogramaThesisFlow
        implements IFabricaCronograma<
                ProjetoThesisFlow,
                AgrupamentoThesisFlow,
                AtividadeThesisFlow,
                ProjetoPesquisaInput,
                CapituloPesquisaInput> {

    @Override
    public ProjetoThesisFlow criarProjeto(ProjetoPesquisaInput input) {
        return new ProjetoThesisFlow(input.titulo(), input.autor(), input.orientador(), input.programa());
    }

    @Override
    public AtividadeThesisFlow criarAtividade(ProjetoThesisFlow projeto, CapituloPesquisaInput input) {
        return new AtividadeThesisFlow(
                projeto,
                input.codigo(),
                input.titulo(),
                input.descricao(),
                null,
                input.posicao(),
                input.inicio(),
                input.prazoEsperadoDias(),
                input.tipo() == null ? TipoSecaoPesquisa.TEXTUAL : input.tipo(),
                input.natureza(),
                input.metaQuantidade(),
                input.unidadeMedida(),
                input.pesoEstimado(),
                input.requerComiteEtica(),
                input.requerCluster());
    }

    @Override
    public AgrupamentoThesisFlow criarGrupo(
            ProjetoThesisFlow projeto,
            String nome,
            @Nullable String codigo,
            @Nullable Agrupamento pai,
            @Nullable Double posicao) {
        return new AgrupamentoThesisFlow(projeto, nome, codigo, pai, posicao, null);
    }
}
