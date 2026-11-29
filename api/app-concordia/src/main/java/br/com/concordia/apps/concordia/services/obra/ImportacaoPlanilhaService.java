package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.concordia.apps.concordia.entities.empresa.Empresa;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.importacao.PlanilhaSinapiBuilder;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ItemPlanilha;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.PlanilhaOrcamento;
import br.com.concordia.apps.concordia.services.hot.importacao.dtos.ResumoImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.DadosObraImportacao;
import br.com.concordia.apps.concordia.services.obra.dtos.ResultadoImportacao;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UC01 — valida a planilha orçamentária já lida, conduz o Builder via Director e persiste a obra com macroetapas,
 * subetapas e itens de serviço.
 */
@Service
public class ImportacaoPlanilhaService {
    public static final String COMPOSICAO_PROPRIA = PlanilhaSinapiBuilder.COMPOSICAO_PROPRIA;

    private final IObraRepository obraRepository;
    private final IEmpresaRepository empresaRepository;
    private final ImportadorCronogramaDirector director;

    public ImportacaoPlanilhaService(IObraRepository obraRepository, IEmpresaRepository empresaRepository) {
        this(obraRepository, empresaRepository, new ImportadorCronogramaDirector());
    }

    @Autowired
    public ImportacaoPlanilhaService(
            IObraRepository obraRepository,
            IEmpresaRepository empresaRepository,
            ImportadorCronogramaDirector director) {
        this.obraRepository = obraRepository;
        this.empresaRepository = empresaRepository;
        this.director = director;
    }

    /** Pré-visualização: valida e resume a planilha sem persistir nada. */
    public ResumoImportacao resumir(PlanilhaOrcamento planilha) {
        return new PlanilhaSinapiBuilder(planilha, null, null).validar();
    }

    @Transactional
    public ResultadoImportacao importar(PlanilhaOrcamento planilha, DadosObraImportacao dados) {
        var builder = new PlanilhaSinapiBuilder(planilha, dados, obterEmpresa(dados));
        var resumo = builder.validar();
        var obra = (ProjetoObra) director.construirCronograma(builder);
        var salva = obraRepository.save(obra);
        return new ResultadoImportacao(salva.getId(), salva.getDescricao(), resumo);
    }

    static boolean isComposicaoPropria(ItemPlanilha item) {
        return PlanilhaSinapiBuilder.isComposicaoPropria(item);
    }

    private Empresa obterEmpresa(DadosObraImportacao dados) {
        if (dados.idEmpresa() == null) {
            return null;
        }
        return empresaRepository
                .findById(dados.idEmpresa())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Empresa com ID %s não foi encontrada no banco".formatted(dados.idEmpresa())));
    }
}
