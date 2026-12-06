package br.com.concordia.apps.concordia.services.hot.criacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.services.frozen.criacao.IFabricaCronograma;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import jakarta.annotation.Nullable;
import jakarta.persistence.EntityNotFoundException;

/** ConcreteFactory: instancia ProjetoObra, AgrupamentoObra e AtividadeObra para o GerenciadorCronograma do núcleo. */
public class FabricaCronogramaObra implements IFabricaCronograma<ProjetoObra, AtividadeObra> {

    private final IEmpresaRepository empresaRepository;

    public FabricaCronogramaObra(IEmpresaRepository empresaRepository) {
        this.empresaRepository = empresaRepository;
    }

    @Override
    public ProjetoObra criarProjeto(Object dados) {
        if (!(dados instanceof ObraInput request)) {
            throw new IllegalArgumentException("Dados inválidos para criação de ProjetoObra.");
        }
        Empresa empresa = null;
        if (request.idEmpresa() != null) {
            empresa = empresaRepository
                    .findById(request.idEmpresa())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Empresa com ID %s não foi encontrada no banco".formatted(request.idEmpresa())));
        }
        return new ProjetoObra(request.descricao(), request.uf(), request.fusoHorario(), empresa);
    }

    @Override
    public AtividadeObra criarAtividade(ProjetoObra projeto, Object dados) {
        if (!(dados instanceof EtapaInput request)) {
            throw new IllegalArgumentException("Dados inválidos para criação de AtividadeObra.");
        }
        AtividadeObra item = new AtividadeObra(
                projeto,
                request.nome(),
                request.descricao(),
                null,
                request.posicao(),
                request.inicio(),
                request.prazoEsperadoDias());
        item.atualizarDadosOrcamento(
                request.nome(),
                request.codigoEap(),
                request.bancoOrcamento(),
                request.codigoComposicao(),
                request.tipoComposicao(),
                request.macroetapa(),
                request.unidadeOrcamento(),
                request.quantidadeOrcada(),
                request.valorUnitarioOrcado(),
                request.valorUnitarioBase(),
                request.percentualBdi(),
                request.valorTotalOrcado());
        return item;
    }

    @Override
    public AgrupamentoObra criarGrupo(
            ProjetoObra projeto,
            String nome,
            @Nullable String codigoEap,
            @Nullable Agrupamento pai,
            @Nullable Double posicao) {
        return new AgrupamentoObra(projeto, nome, codigoEap, pai, posicao);
    }
}
