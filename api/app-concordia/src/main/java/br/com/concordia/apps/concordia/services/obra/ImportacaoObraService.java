package br.com.concordia.apps.concordia.services.obra;

import br.com.chronos.services.hot.importacao.ImportadorCronogramaDirector;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.importacao.EapCsvBuilder;
import br.com.concordia.apps.concordia.services.obra.dtos.ImportacaoObraInput;
import br.com.concordia.apps.concordia.services.obra.dtos.ImportacaoObraOutput;
import jakarta.persistence.EntityNotFoundException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportacaoObraService {
    private final IObraRepository obraRepository;
    private final ImportadorCronogramaDirector director;

    public ImportacaoObraService(IObraRepository obraRepository) {
        this(obraRepository, new ImportadorCronogramaDirector());
    }

    @Autowired
    public ImportacaoObraService(IObraRepository obraRepository, ImportadorCronogramaDirector director) {
        this.obraRepository = obraRepository;
        this.director = director;
    }

    @Transactional
    public ImportacaoObraOutput importar(UUID idObra, ImportacaoObraInput input) {
        var obra = obraRepository
                .findById(idObra)
                .orElseThrow(() -> new EntityNotFoundException("Obra com ID %s não foi encontrada".formatted(idObra)));

        var builder = new EapCsvBuilder(obra, input.linhas());
        var estruturada = (ProjetoObra) director.construirCronograma(builder);
        obraRepository.save(estruturada);
        return new ImportacaoObraOutput(estruturada.getId(), builder.getItensCriados());
    }
}
