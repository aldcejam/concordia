package br.com.concordia.apps.concordia.services.hot.importacao;

import br.com.chronos.entities.hierarquia.Agrupamento;
import br.com.chronos.services.hot.importacao.ICronogramaBuilder;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.exceptions.PlanilhaInvalidaException;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ErroImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import java.util.ArrayList;
import java.util.List;

public abstract class ImportacaoObraBuilder implements ICronogramaBuilder {
    protected static final String SEPARADOR_MACROETAPA = " › ";

    private static final double INTERVALO_POSICAO = 1000.0;

    private final DadosObraImportacao dados;
    private final Empresa empresa;
    private ResumoImportacao resumo;
    private ProjetoObra obra;
    private int posicao;

    protected ImportacaoObraBuilder(DadosObraImportacao dados, Empresa empresa) {
        this.dados = dados;
        this.empresa = empresa;
    }

    public final ResumoImportacao validar() {
        if (resumo == null) {
            resumo = montarResumo();
        }
        return resumo;
    }

    protected abstract ResumoImportacao montarResumo();

    protected abstract void montarArvore();

    @Override
    public final void buildCabecalhoProjeto() {
        ResumoImportacao resumoValidado = validar();
        String descricao = dados.descricao() == null || dados.descricao().isBlank()
                ? resumoValidado.nomeObra()
                : dados.descricao().trim();
        if (descricao == null || descricao.isBlank()) {
            List<ErroImportacao> erros = new ArrayList<>(resumoValidado.erros());
            erros.add(ErroImportacao.geral("Informe a descrição da obra: o arquivo não contém o nome da obra."));
            throw new PlanilhaInvalidaException(erros);
        }
        if (!resumoValidado.valida()) {
            throw new PlanilhaInvalidaException(resumoValidado.erros());
        }
        this.obra = new ProjetoObra(descricao, dados.uf(), dados.fusoHorario(), empresa);
    }

    @Override
    public final void buildArvoreCronogramas() {
        if (obra == null) {
            throw new IllegalStateException("Cabeçalho do projeto deve ser construído antes da árvore de etapas.");
        }
        montarArvore();
    }

    @Override
    public final ProjetoObra getProjetoEstruturado() {
        return obra;
    }

    protected final AgrupamentoObra adicionarGrupo(String nome, String codigo, Agrupamento pai) {
        AgrupamentoObra grupo = new AgrupamentoObra(obra, nome, codigo, pai, proximaPosicao());
        obra.adicionarCronograma(grupo, pai);
        return grupo;
    }

    protected final AtividadeObra adicionarEtapa(String descricao, Agrupamento pai) {
        AtividadeObra etapa = new AtividadeObra(obra, descricao, descricao, pai, proximaPosicao(), null, null);
        obra.adicionarCronograma(etapa, pai);
        return etapa;
    }

    private double proximaPosicao() {
        return ++posicao * INTERVALO_POSICAO;
    }
}
