package br.com.concordia.apps.concordia.services.hot.importacao;

import br.com.chronos.services.hot.importacao.ICronogramaBuilder;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.exceptions.PlanilhaInvalidaException;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ErroImportacao;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import java.util.ArrayList;

/**
 * Base dos ConcreteBuilders de importação de obra: cada formato de arquivo (planilha SINAPI, EAP em CSV) valida e
 * resume o próprio conteúdo ({@link #validar()}) e monta a árvore; a criação da obra é comum a todos.
 */
public abstract class ImportacaoObraBuilder implements ICronogramaBuilder {

    protected final DadosObraImportacao dados;
    protected final Empresa empresa;
    protected ProjetoObra obra;

    protected ImportacaoObraBuilder(DadosObraImportacao dados, Empresa empresa) {
        this.dados = dados;
        this.empresa = empresa;
    }

    /** Valida o conteúdo e devolve o resumo da EAP, sem persistir; erros ficam em {@code erros}. */
    public abstract ResumoImportacao validar();

    @Override
    public void buildCabecalhoProjeto() {
        ResumoImportacao resumo = validar();
        String descricao = dados.descricao() == null || dados.descricao().isBlank()
                ? resumo.nomeObra()
                : dados.descricao().trim();
        if (descricao == null || descricao.isBlank()) {
            ArrayList<ErroImportacao> erros = new ArrayList<>(resumo.erros());
            erros.add(ErroImportacao.geral("Informe a descrição da obra: o arquivo não contém o nome da obra."));
            throw new PlanilhaInvalidaException(erros);
        }
        if (!resumo.valida()) {
            throw new PlanilhaInvalidaException(resumo.erros());
        }
        this.obra = new ProjetoObra(descricao, dados.uf(), dados.fusoHorario(), empresa);
    }

    @Override
    public ProjetoObra getProjetoEstruturado() {
        return obra;
    }
}
