package br.com.concordia.apps.concordia.services.obra;

import static org.junit.jupiter.api.Assertions.*;

import br.com.chronos.entities.dependencia.Dependencia;
import br.com.chronos.port.IDependenciaRepository;
import br.com.chronos.services.frozen.dependencias.GerenciadorDependencias;
import br.com.chronos.services.frozen.dependencias.TipoDependencia;
import br.com.chronos.services.hot.reprogramacao.dtos.PlanoReprogramacao;
import br.com.chronos.services.hot.reprogramacao.dtos.SugestaoAdiantamento;
import br.com.concordia.apps.concordia.entities.hierarquia.AtividadeObra;
import br.com.concordia.apps.concordia.entities.hierarquia.ProjetoObra;
import br.com.concordia.apps.concordia.entities.hierarquia.valueobjects.UnidadeFederativa;
import br.com.concordia.apps.concordia.port.IIaReprogramacaoClient;
import br.com.concordia.apps.concordia.port.IObraRepository;
import br.com.concordia.apps.concordia.port.dtos.RespostaIa;
import br.com.concordia.apps.concordia.port.dtos.SugestaoIaResultado;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.RecomendacaoCanteiroObra;
import br.com.concordia.apps.concordia.services.hot.reprogramacao.VerificadorAtrasosObra;
import br.com.concordia.apps.concordia.services.obra.dtos.SugestaoAtrasoInput;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class SugestaoAdiantamentoServiceTest {

    private IObraRepository obraRepository;
    private IIaReprogramacaoClient iaClient;
    private IDependenciaRepository dependenciaRepository;
    private VerificadorAtrasosObra verificador;

    @BeforeEach
    void setUp() {
        obraRepository = Mockito.mock(IObraRepository.class);
        iaClient = Mockito.mock(IIaReprogramacaoClient.class);
        dependenciaRepository = Mockito.mock(IDependenciaRepository.class);
        verificador = new VerificadorAtrasosObra(
                new RecomendacaoCanteiroObra(iaClient),
                new GerenciadorDependencias(dependenciaRepository),
                obraRepository);
    }

    @Test
    void deveRetornarMensagemExplicativaQuandoIaNaoIdentificaEtapas() {
        UUID obraId = UUID.randomUUID();
        ProjetoObra obra = new ProjetoObra("Reforma Geral", UnidadeFederativa.CE, ZoneId.of("America/Fortaleza"), null);
        ReflectionTestUtils.setField(obra, "id", obraId);

        UUID idEtapa1 = UUID.randomUUID();
        UUID idEtapa2 = UUID.randomUUID();

        AtividadeObra item1 =
                new AtividadeObra(obra, "Demolição e Limpeza", "Demolição e Limpeza", null, 1000.0, null, 10);
        ReflectionTestUtils.setField(item1, "id", idEtapa1);
        item1.atualizarDadosOrcamento(
                "Demolição e Limpeza", "1.1", null, null, null, null, null, null, null, null, null, null);
        obra.adicionarCronograma(item1, null);

        AtividadeObra item2 =
                new AtividadeObra(obra, "Estrutura e Alvenaria", "Estrutura e Alvenaria", null, 2000.0, null, 20);
        ReflectionTestUtils.setField(item2, "id", idEtapa2);
        item2.atualizarDadosOrcamento(
                "Estrutura e Alvenaria", "1.2", null, null, null, null, null, null, null, null, null, null);
        obra.adicionarCronograma(item2, null);

        String mensagemIa =
                "Devido à dependência estrutural direta, não foi possível identificar etapas passíveis de adiantamento.";
        Mockito.when(obraRepository.findById(obraId)).thenReturn(Optional.of(obra));
        Mockito.when(iaClient.sugerirAdiantamento(
                        Mockito.any(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new RespostaIa(mensagemIa, List.of()));

        SugestaoAtrasoInput request = new SugestaoAtrasoInput(idEtapa1, "Chuva intensa", 7);
        PlanoReprogramacao response = verificador.analisarAtraso(obraId, request);

        assertNotNull(response);
        assertEquals(idEtapa1, response.atividadeAtrasadaId());
        assertEquals("Demolição e Limpeza", response.atividadeAtrasadaNome());
        assertEquals("Chuva intensa", response.motivo());
        assertEquals(7, response.diasAtraso());
        assertTrue(response.sugestoes().isEmpty(), "Não deve conter sugestões inventadas de fallback");
        assertEquals(mensagemIa, response.parecer());
    }

    @Test
    void deveRetornarSugestoesEnriquecidasQuandoIaRetornaRecomendacoes() {
        UUID obraId = UUID.randomUUID();
        ProjetoObra obra =
                new ProjetoObra("Edifício Solar", UnidadeFederativa.SP, ZoneId.of("America/Sao_Paulo"), null);
        ReflectionTestUtils.setField(obra, "id", obraId);

        UUID idEtapa1 = UUID.randomUUID();
        UUID idEtapa2 = UUID.randomUUID();

        AtividadeObra item1 = new AtividadeObra(obra, "Fundação", "Fundação", null, 1000.0, null, 30);
        ReflectionTestUtils.setField(item1, "id", idEtapa1);
        item1.atualizarDadosOrcamento("Fundação", "1.0", null, null, null, null, null, null, null, null, null, null);
        obra.adicionarCronograma(item1, null);

        AtividadeObra item2 = new AtividadeObra(obra, "Armação e Formas", "Armação e Formas", null, 2000.0, null, 20);
        ReflectionTestUtils.setField(item2, "id", idEtapa2);
        item2.atualizarDadosOrcamento(
                "Armação e Formas", "2.0", null, null, null, null, null, null, null, null, null, null);
        obra.adicionarCronograma(item2, null);

        Mockito.when(obraRepository.findById(obraId)).thenReturn(Optional.of(obra));
        Mockito.when(iaClient.sugerirAdiantamento(
                        Mockito.any(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(new RespostaIa(
                        "Etapas identificadas.",
                        List.of(new SugestaoIaResultado(
                                idEtapa2, "Pré-montagem das formas em paralelo na bancada de corte."))));

        SugestaoAtrasoInput request = new SugestaoAtrasoInput(idEtapa1, "Atraso no fornecimento de concreto", 5);
        PlanoReprogramacao response = verificador.analisarAtraso(obraId, request);

        assertNotNull(response);
        assertEquals(1, response.sugestoes().size());
        SugestaoAdiantamento sugestao = response.sugestoes().get(0);
        assertEquals(idEtapa2, sugestao.atividadeId());
        assertEquals("Armação e Formas", sugestao.nome());
        assertEquals("Pré-montagem das formas em paralelo na bancada de corte.", sugestao.justificativa());
        assertEquals("Etapas identificadas.", response.parecer());
    }

    @Test
    void deveSelecionarNoMaximoTresCandidatasPorOrcamentoQuandoIaIndisponivel() {
        UUID obraId = UUID.randomUUID();
        ProjetoObra obra = new ProjetoObra("Teste", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        ReflectionTestUtils.setField(obra, "id", obraId);

        AtividadeObra atrasada = adicionarAtividade(obra, "Atrasada", 1, 10);
        adicionarAtividade(obra, "Menor", 2, 20);
        AtividadeObra maior = adicionarAtividade(obra, "Maior", 3, 90);
        AtividadeObra segunda = adicionarAtividade(obra, "Segunda", 4, 80);
        AtividadeObra terceira = adicionarAtividade(obra, "Terceira", 5, 70);
        AtividadeObra iniciada = adicionarAtividade(obra, "Iniciada", 6, 1000);
        iniciada.registrarMedicao(BigDecimal.TEN, BigDecimal.TEN, null, null, 0);
        AtividadeObra concluida = adicionarAtividade(obra, "Concluída", 7, 2000);
        concluida.registrarMedicao(BigDecimal.valueOf(100), BigDecimal.TEN, null, null, 0);

        Mockito.when(obraRepository.findById(obraId)).thenReturn(Optional.of(obra));
        Mockito.when(iaClient.sugerirAdiantamento(
                        Mockito.any(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(RespostaIa.indisponivel("Sem chave"));

        PlanoReprogramacao resposta =
                verificador.analisarAtraso(obraId, new SugestaoAtrasoInput(atrasada.getId(), "Chuva", 5));
        assertEquals(
                List.of(maior.getId(), segunda.getId(), terceira.getId()),
                resposta.sugestoes().stream().map(s -> s.atividadeId()).toList());
        assertTrue(resposta.parecer().contains("Análise local"));
    }

    @Test
    void deveExcluirDependentesDiretasIndiretasEBloqueadasDaSelecaoLocal() {
        UUID obraId = UUID.randomUUID();
        ProjetoObra obra = new ProjetoObra("Teste", UnidadeFederativa.RN, ZoneId.of("America/Fortaleza"), null);
        ReflectionTestUtils.setField(obra, "id", obraId);

        AtividadeObra atrasada = adicionarAtividade(obra, "Atrasada", 1, 10);
        AtividadeObra direta = adicionarAtividade(obra, "Direta", 2, 100);
        AtividadeObra indireta = adicionarAtividade(obra, "Indireta", 3, 100);
        AtividadeObra livre = adicionarAtividade(obra, "Livre", 4, 50);
        AtividadeObra bloqueada = adicionarAtividade(obra, "Bloqueada", 5, 100);

        Mockito.when(obraRepository.findById(obraId)).thenReturn(Optional.of(obra));
        Mockito.when(dependenciaRepository.findByProjetoId(obraId))
                .thenReturn(List.of(
                        dependencia(obra, atrasada, direta),
                        dependencia(obra, direta, indireta),
                        dependencia(obra, livre, bloqueada)));
        Mockito.when(iaClient.sugerirAdiantamento(
                        Mockito.any(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyList()))
                .thenReturn(RespostaIa.indisponivel("Sem chave"));

        PlanoReprogramacao resposta =
                verificador.analisarAtraso(obraId, new SugestaoAtrasoInput(atrasada.getId(), "Chuva", 5));
        assertEquals(
                List.of(livre.getId()),
                resposta.sugestoes().stream().map(s -> s.atividadeId()).toList());
    }

    private Dependencia dependencia(ProjetoObra obra, AtividadeObra de, AtividadeObra para) {
        return new Dependencia(obra, de, para, TipoDependencia.FI, 0, true);
    }

    private AtividadeObra adicionarAtividade(ProjetoObra obra, String nome, int posicao, int valor) {
        AtividadeObra item = new AtividadeObra(obra, nome, nome, null, (double) posicao, null, 10);
        ReflectionTestUtils.setField(item, "id", UUID.randomUUID());
        item.atualizarDadosOrcamento(
                nome, "1." + posicao, null, null, null, null, null, null, null, null, null, BigDecimal.valueOf(valor));
        obra.adicionarCronograma(item, null);
        return item;
    }
}
