package br.com.concordia.apps.concordia.services.obra;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.criacao.GerenciadorCronograma;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.concordia.apps.concordia.entities.hierarquia.AgrupamentoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.port.IEmpresaRepository;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.services.hot.criacao.FabricaCronogramaObra;
import br.com.concordia.apps.concordia.services.hot.medicao.RegraFinanceiraObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.RecomendacaoCanteiroObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaInput;
import br.com.concordia.apps.concordia.services.obra.dtos.EtapaOutput;
import br.com.concordia.apps.concordia.services.obra.dtos.ObraInput;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ObraServiceReordenacaoTest {

    private IObraRepository obraRepository;
    private ObraService obraService;

    @BeforeEach
    void setUp() {
        obraRepository = mock(IObraRepository.class);
        IEmpresaRepository empresaRepository = mock(IEmpresaRepository.class);
        IObraMapper obraMapper = mock(IObraMapper.class);
        IDependenciaRepository deps = mock(IDependenciaRepository.class);
        RegraFinanceiraObra regraProgresso = new RegraFinanceiraObra();
        GerenciadorCronograma<ProjetoObra, AgrupamentoObra, AtividadeObra, ObraInput, EtapaInput> cronograma =
                new GerenciadorCronograma<>(new FabricaCronogramaObra(empresaRepository), obraRepository, deps);
        VerificadorAtrasosObra verificadorAtrasos = new VerificadorAtrasosObra(
                new RecomendacaoCanteiroObra(mock()), new GerenciadorDependencias(deps), obraRepository);
        CronogramaObraService cronogramaObraService =
                new CronogramaObraService(empresaRepository, obraMapper, regraProgresso, cronograma);
        obraService = new ObraService(cronogramaObraService, cronograma, null, verificadorAtrasos, null);
    }

    @Test
    void deveReordenarEtapaParaFicarLogoAposEtapaAtrasada() {
        UUID obraId = UUID.randomUUID();
        ProjetoObra obra =
                new ProjetoObra("Construção Hospitalar", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        ReflectionTestUtils.setField(obra, "id", obraId);

        UUID idEtapa1 = UUID.randomUUID();
        UUID idEtapa2 = UUID.randomUUID();
        UUID idEtapa3 = UUID.randomUUID();

        AtividadeObra item1 = new AtividadeObra(obra, "Demolição", "Demolição", null, 1000.0, null, 10);
        ReflectionTestUtils.setField(item1, "id", idEtapa1);
        item1.atualizarDadosOrcamento("Demolição", "1.1", null, null, null, "1.0", "UN", null, null, null, null, null);
        obra.adicionarCronograma(item1, null);

        AtividadeObra item2 = new AtividadeObra(obra, "Alvenaria", "Alvenaria", null, 2000.0, null, 20);
        ReflectionTestUtils.setField(item2, "id", idEtapa2);
        item2.atualizarDadosOrcamento("Alvenaria", "1.2", null, null, null, "1.0", "UN", null, null, null, null, null);
        obra.adicionarCronograma(item2, null);

        AtividadeObra item3 = new AtividadeObra(obra, "Pintura", "Pintura", null, 3000.0, null, 15);
        ReflectionTestUtils.setField(item3, "id", idEtapa3);
        item3.atualizarDadosOrcamento("Pintura", "1.3", null, null, null, "1.0", "UN", null, null, null, null, null);
        obra.adicionarCronograma(item3, null);

        when(obraRepository.findById(obraId)).thenReturn(Optional.of(obra));

        List<EtapaOutput> resultado = obraService.reordenarEtapa(obraId, idEtapa1, idEtapa3);

        assertEquals(3, resultado.size());
        assertEquals("Demolição", resultado.get(0).nome());
        assertEquals("Pintura", resultado.get(1).nome());
        assertEquals("Alvenaria", resultado.get(2).nome());

        assertEquals(1500.0, item3.getPosicao());
        verify(obraRepository).save(obra);
    }
}
