package br.com.concordia.apps.devflow.services.hot.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.services.frozen.criacao.IFabricaCronograma;
import br.com.concordia.apps.devflow.entities.hierarquia.AgrupamentoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.AtividadeDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.entities.hierarquia.valueobjects.TipoItemBacklog;
import br.com.concordia.apps.devflow.services.projeto.dtos.ProjetoSoftwareInput;
import br.com.concordia.apps.devflow.services.projeto.dtos.UserStoryInput;
import jakarta.annotation.Nullable;

/** ConcreteFactory: instancia ProjetoDevFlow, AgrupamentoDevFlow e AtividadeDevFlow para o GerenciadorCronograma do núcleo. */
public class FabricaCronogramaDevFlow implements IFabricaCronograma<ProjetoDevFlow, AtividadeDevFlow> {

    @Override
    public ProjetoDevFlow criarProjeto(Object dados) {
        if (!(dados instanceof ProjetoSoftwareInput input)) {
            throw new IllegalArgumentException("Dados inválidos para criação de ProjetoDevFlow.");
        }
        return new ProjetoDevFlow(input.descricao(), input.velocityPontos(), input.repositorio());
    }

    @Override
    public AtividadeDevFlow criarAtividade(ProjetoDevFlow projeto, Object dados) {
        if (!(dados instanceof UserStoryInput input)) {
            throw new IllegalArgumentException("Dados inválidos para criação de AtividadeDevFlow.");
        }
        return new AtividadeDevFlow(
                projeto,
                input.chave(),
                input.titulo(),
                input.descricao(),
                null,
                input.posicao(),
                input.inicio(),
                input.prazoEsperadoDias(),
                input.tipo() == null ? TipoItemBacklog.HISTORIA : input.tipo(),
                input.storyPoints(),
                input.valorNegocio(),
                input.squad(),
                input.branch(),
                input.horasEstimadas(),
                input.criteriosAceite());
    }

    @Override
    public AgrupamentoDevFlow criarGrupo(
            ProjetoDevFlow projeto,
            String nome,
            @Nullable String codigoEap,
            @Nullable Agrupamento pai,
            @Nullable Double posicao) {
        return new AgrupamentoDevFlow(projeto, nome, codigoEap, pai, posicao, null);
    }
}
