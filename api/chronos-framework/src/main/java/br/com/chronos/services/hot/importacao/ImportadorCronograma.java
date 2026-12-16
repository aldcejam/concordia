package br.com.chronos.services.hot.importacao;

import br.com.chronos.entities.hierarquia.Atividade;
import br.com.chronos.entities.hierarquia.Projeto;
import br.com.chronos.services.hot.importacao.dtos.VinculoImportado;
import java.util.ArrayList;
import java.util.List;

/**
 * Hot spot de importação (Template Method): o núcleo fixa a ordem da montagem (cabeçalho, árvore e dependências) e
 * cada aplicação diz como ler a sua fonte. As dependências só são declaradas aqui; o GerenciadorCronograma as grava.
 */
public abstract class ImportadorCronograma<TipoProjeto extends Projeto> {

    private final List<VinculoImportado> vinculos = new ArrayList<>();

    public final TipoProjeto importar() {
        vinculos.clear();
        TipoProjeto projeto = criarProjeto();
        montarArvore(projeto);
        montarDependencias(projeto);
        return projeto;
    }

    public final List<VinculoImportado> getVinculos() {
        return List.copyOf(vinculos);
    }

    protected abstract TipoProjeto criarProjeto();

    protected abstract void montarArvore(TipoProjeto projeto);

    /** Hook: só as aplicações cuja fonte traz precedências o sobrescrevem, chamando {@link #vincular}. */
    protected void montarDependencias(TipoProjeto projeto) {}

    /** Vínculo Fim → Início obrigatório, sem desfasamento: o padrão do núcleo. */
    protected final void vincular(Atividade predecessora, Atividade sucessora) {
        vinculos.add(new VinculoImportado(predecessora, sucessora, null, null, null));
    }
}
