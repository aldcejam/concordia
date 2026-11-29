package br.com.concordia.apps.devflow.services.projeto;

import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.concordia.apps.devflow.entities.hierarquia.ProjetoDevFlow;
import br.com.concordia.apps.devflow.port.IProjetoSoftwareRepository;
import br.com.concordia.apps.devflow.services.hot.importacao.BacklogJsonBuilder;
import br.com.concordia.apps.devflow.services.hot.importacao.dtos.BacklogImportado;
import br.com.concordia.apps.devflow.services.projeto.dtos.ImportacaoBacklogOutput;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Importa um backlog: o Director conduz o BacklogJsonBuilder e as dependências são gravadas após o projeto. */
@Service
public class ImportacaoBacklogService {

    private final IProjetoSoftwareRepository repository;
    private final IDependenciaRepository dependenciaRepository;
    private final ImportadorCronogramaDirector director;

    public ImportacaoBacklogService(
            IProjetoSoftwareRepository repository,
            IDependenciaRepository dependenciaRepository,
            ImportadorCronogramaDirector director) {
        this.repository = repository;
        this.dependenciaRepository = dependenciaRepository;
        this.director = director;
    }

    @Transactional
    public ImportacaoBacklogOutput importar(BacklogImportado backlog) {
        var builder = new BacklogJsonBuilder(backlog);
        var projeto = (ProjetoDevFlow) director.construirCronograma(builder);
        var salvo = repository.save(projeto);
        builder.getDependencias().forEach(dependenciaRepository::save);
        return new ImportacaoBacklogOutput(
                salvo.getId(),
                salvo.getDescricao(),
                builder.getQuantidadeEpicos(),
                builder.getQuantidadeItens(),
                builder.getDependencias().size());
    }
}
