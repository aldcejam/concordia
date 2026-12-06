package br.com.concordia.apps.concordia.infra.clients.ia;

import static org.junit.jupiter.api.Assertions.*;

import br.com.concordia.apps.concordia.infra.configs.ia.ConcordiaIaProperties;
import br.com.concordia.apps.concordia.port.dtos.EtapaCandidata;
import br.com.concordia.apps.concordia.port.dtos.RespostaIa;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class OpenAiReprogramacaoClientTest {

    @Test
    void deveRetornarMensagemExplicativaQuandoNaoConfigurado() {
        ConcordiaIaProperties properties =
                ConcordiaIaProperties.of("", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini", 30, 0.2);
        RestClient restClient = RestClient.builder().build();
        JsonMapper jsonMapper = JsonMapper.builder().build();

        OpenAiReprogramacaoClient client = new OpenAiReprogramacaoClient(restClient, properties, jsonMapper);

        EtapaCandidata atrasada = new EtapaCandidata(UUID.randomUUID(), "1.1", "Fundação");
        List<EtapaCandidata> candidatas = List.of(new EtapaCandidata(UUID.randomUUID(), "1.2", "Alvenaria"));

        RespostaIa resposta = client.sugerirAdiantamento(atrasada, "Chuva", 3, candidatas);
        assertNotNull(resposta);
        assertTrue(resposta.sugestoes().isEmpty());
        assertNotNull(resposta.mensagem());
        assertTrue(resposta.mensagem().contains("não está configurada"));
        assertFalse(resposta.disponivel());
    }

    @Test
    void deveRetornarMensagemExplicativaQuandoNaoHaEtapasCandidatas() {
        ConcordiaIaProperties properties =
                ConcordiaIaProperties.of("sk-teste", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini", 30, 0.2);
        RestClient restClient = RestClient.builder().build();
        JsonMapper jsonMapper = JsonMapper.builder().build();

        OpenAiReprogramacaoClient client = new OpenAiReprogramacaoClient(restClient, properties, jsonMapper);

        EtapaCandidata atrasada = new EtapaCandidata(UUID.randomUUID(), "1.1", "Fundação");

        RespostaIa resposta = client.sugerirAdiantamento(atrasada, "Chuva", 3, List.of());
        assertNotNull(resposta);
        assertTrue(resposta.sugestoes().isEmpty());
        assertNotNull(resposta.mensagem());
        assertTrue(resposta.mensagem().contains("não possui outras etapas"));
    }
}
