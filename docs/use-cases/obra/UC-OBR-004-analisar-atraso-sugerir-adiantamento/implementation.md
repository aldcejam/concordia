# Implementação Técnica — UC-OBR-004 (Analisar Atraso e Gerar Sugestões de Adiantamento)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada UI (Página e Modal) | `web/src/pages/TimelinePage.tsx`, `web/src/components/molecules/SugestaoAtrasoModal/SugestaoAtrasoModal.tsx` | `TimelinePage.handleAnalisarAtraso()`, `SugestaoAtrasoModal` | Abre o modal de atraso, coleta `motivo` e `diasAtraso`, aciona a mutação e renderiza o parecer técnico e os botões `"Adiantar esta Etapa"` |
| Cliente HTTP Gerado | `web/src/api/generated/obras/obras.ts` | `analisarAtraso()`, `useAnalisarAtraso()` | Envia `POST /api/obras/{id}/analise-atraso` |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/ObraController.java` | `ObraController.analisarAtraso()` | Recebe `POST /api/obras/{id}/analise-atraso` com `@Valid SugestaoAtrasoRequest` |
| DTOs REST | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/SugestaoAtrasoRequest.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/ReprogramacaoSimplificadaResponse.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/SugestaoEtapaResponse.java` | `SugestaoAtrasoRequest`, `ReprogramacaoSimplificadaResponse`, `SugestaoEtapaResponse` | Contratos de entrada (`etapaId`, `motivo`, `diasAtraso`) e saída (`mensagem`, `sugestoes`) |
| Aplicação | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/ObraService.java` | `ObraService.analisarAtraso()` | Abre a transação e delega ao verificador da obra |
| Template do núcleo (frozen) | `api/chronos-framework/src/main/java/br/com/chronos/services/hot/reprogramacao/VerificadorAtrasosERecomendacao.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/acesso/AcessoProjeto.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/dependencias/GerenciadorDependencias.java`, `api/chronos-framework/src/main/java/br/com/chronos/entities/dependencia/valueobjects/GrafoDependencias.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/dependencias/RegraLiberacao.java` | `VerificadorAtrasosERecomendacao.analisarAtraso()` (`final`), `GerenciadorDependencias.buscarCandidatasIndependentes()`, `GrafoDependencias.buscarDescendentes()`, `RegraLiberacao.estaSatisfeita()` | Carrega a obra, identifica a etapa atrasada e filtra as candidatas elegíveis (`RN-OBR-003`) antes de chamar a regra de recomendação |
| Hot spots da obra | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/reprogramacao/VerificadorAtrasosObra.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/reprogramacao/RecomendacaoCanteiroObra.java` | `VerificadorAtrasosObra.montarContexto()`, `RecomendacaoCanteiroObra.recomendar()` | Monta o contexto (estima os dias de atraso quando não vêm no pedido), aciona a porta `IIaReprogramacaoClient`, executa o fallback local se necessário e valida os IDs retornados |
| Porta e Adaptador de IA | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/port/IIaReprogramacaoClient.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/clients/ia/OpenAiReprogramacaoClient.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/configs/ia/ConcordiaIaProperties.java` | `IIaReprogramacaoClient.sugerirAdiantamento()`, `OpenAiReprogramacaoClient.sugerirAdiantamento()`, `ConcordiaIaProperties` | Monta prompts de engenharia civil, consome `POST /chat/completions` via `RestClient`, sanitiza blocos Markdown JSON e trata indisponibilidades |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - `POST /api/obras/{id}/analise-atraso` recebe `SugestaoAtrasoRequest` (`etapaId` `@NotNull`, `motivo` `@NotBlank`, `diasAtraso` `@NotNull`).
2. **Controle Transacional e Persistência:**
   - `ObraService.analisarAtraso()` é `@Transactional` e delega a `VerificadorAtrasosObra.analisarAtraso(obraId, input)`, método `final` herdado de `VerificadorAtrasosERecomendacao`. Nenhuma escrita no banco é realizada.
   - O template carrega a obra e as etapas pelo `AcessoProjeto` (já como `AtividadeObra`), monta o contexto pelo hot spot `montarContexto()` e identifica a etapa atrasada.
   - `GerenciadorDependencias.buscarCandidatasIndependentes(atrasada)` lê as dependências da obra (`IDependenciaRepository.findByProjetoId`), monta o `GrafoDependencias` e exclui a própria atrasada, as etapas já iniciadas (`estaIniciada()`), as que pertencem a `grafo.buscarDescendentes(idAtrasada)` e as que têm vínculo obrigatório não satisfeito em `RegraLiberacao.estaSatisfeita()`.
   - Sem candidatas, o núcleo devolve o parecer padrão e a lista vazia sem chamar a regra da obra nem a IA.
3. **Integração Externa e Fallback Local:**
   - `RecomendacaoCanteiroObra.recomendar()` chama `IIaReprogramacaoClient.sugerirAdiantamento()`. `OpenAiReprogramacaoClient` verifica `properties.isConfigured()`; com `apiKey` vazia ou exceção HTTP/JSON, retorna `RespostaIa.indisponivel(...)` (`disponivel = false`).
   - Somente quando `respostaIa == null || !respostaIa.disponivel()` a regra usa o fallback local `priorizarMaiorValorRS()` (até 3 candidatas por `valorTotalOrcado` decrescente e, no empate, pela menor posição).
   - Por fim, `correlacionarSugestoes()` descarta qualquer `etapaId` retornado pela IA que não esteja entre as candidatas.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Nunca Pular a Pós-Validação das Sugestões da IA:** Mesmo que apenas candidatas elegíveis sejam enviadas no prompt, `correlacionarSugestoes()` deve sempre validar cada `sugestao.etapaId()` contra o mapa das candidatas para impedir que UUIDs alucinados pelo modelo cheguem ao usuário.
- **Nunca Acionar Fallback Local Quando `disponivel == true`:** Quando o provedor de IA está configurado e responde um JSON válido com `"sugestoes": []` (`disponivel = true`), a regra deve respeitar o parecer técnico da IA e retornar lista vazia sem sobrescrevê-la com `priorizarMaiorValorRS()`.
- **Nunca Filtrar Candidatas na Regra da Obra:** A elegibilidade (`RN-OBR-003`) é do núcleo (`GerenciadorDependencias`); a regra da obra recebe as candidatas prontas e só prioriza.
- **Sanitização de Cercas Markdown no Adaptador IA:** `OpenAiReprogramacaoClient.sanitizarJson()` deve remover prefixos ` ```json ` e sufixos ` ``` ` antes de desserializar a resposta, pois modelos compatíveis com OpenAI frequentemente cercam o JSON com blocos de código Markdown.

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Gestor as Engenheiro / Gestor
    participant Modal as SugestaoAtrasoModal (Web)
    participant API as ObraController
    participant Svc as ObraService
    participant Ver as VerificadorAtrasosObra (template do núcleo)
    participant Deps as GerenciadorDependencias / GrafoDependencias / RegraLiberacao
    participant Regra as RecomendacaoCanteiroObra
    participant IA as OpenAiReprogramacaoClient

    Gestor->>Modal: Informa motivo + dias de atraso e clica em "Consultar IA"
    Modal->>API: POST /api/obras/{id}/analise-atraso
    API->>Svc: analisarAtraso(obraId, SugestaoAtrasoInput)
    Svc->>Ver: analisarAtraso(obraId, input)
    Ver->>Ver: carregar obra (AcessoProjeto) e montarContexto(projeto, input)
    Ver->>Deps: buscarCandidatasIndependentes(atrasada)
    Deps-->>Ver: candidatas elegíveis (AtividadeObra)
    alt Sem etapas disponíveis
        Ver-->>Svc: PlanoReprogramacao(parecer padrão, sugestoes=[])
    else Com etapas disponíveis
        Ver->>Regra: recomendar(atrasada, candidatas, contexto)
        Regra->>IA: sugerirAdiantamento(atrasada, motivo, dias, candidatas)
        alt IA disponível (disponivel == true)
            IA-->>Regra: RespostaIa(mensagem, sugestoes, true)
        else IA não configurada ou erro/timeout (disponivel == false)
            IA-->>Regra: RespostaIa.indisponivel(...)
            Regra->>Regra: priorizarMaiorValorRS(candidatas) (Top 3 por valorTotalOrcado DESC)
        end
        Regra->>Regra: correlacionarSugestoes()
        Regra-->>Ver: ResultadoRecomendacao(parecer, sugestoes)
        Ver-->>Svc: PlanoReprogramacao
    end
    Svc-->>API: PlanoReprogramacao
    API-->>Modal: 200 OK (ReprogramacaoSimplificadaResponse)
    Modal-->>Gestor: Exibe diagnóstico, parecer e botões "Adiantar esta Etapa"
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-004-C01`, `RN-OBR-003` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/SugestaoAdiantamentoServiceTest.java` | `deveRetornarSugestoesEnriquecidasQuandoIaRetornaRecomendacoes` |
| `UC-OBR-004-C02`, `RN-OBR-002`, `RN-OBR-003` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/SugestaoAdiantamentoServiceTest.java` | `deveSelecionarNoMaximoTresCandidatasPorOrcamentoQuandoIaIndisponivel`, `deveExcluirDependentesDiretasIndiretasEBloqueadasDaSelecaoLocal` |
| `UC-OBR-004-C02` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/clients/ia/OpenAiReprogramacaoClientTest.java` | `deveRetornarMensagemExplicativaQuandoNaoConfigurado` |
| `UC-OBR-004-C03`, `RN-OBR-003` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/SugestaoAdiantamentoServiceTest.java` | `deveRetornarMensagemExplicativaQuandoIaNaoIdentificaEtapas` |
| `UC-OBR-004-C04` | Unitário (Backend) | `api/chronos-framework/src/test/java/br/com/chronos/services/hot/reprogramacao/VerificadorAtrasosERecomendacaoTest.java` | `semCandidataDevolveOParecerDoNucleoSemChamarARegra` |
| `UC-OBR-004-C04` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/clients/ia/OpenAiReprogramacaoClientTest.java` | `deveRetornarMensagemExplicativaQuandoNaoHaEtapasCandidatas` |
| `UC-OBR-004-C01`, `UC-OBR-004-C03`, `UC-OBR-004-C04` | Componente (Frontend) | `web/src/tests/SugestaoAtrasoModal.component.test.tsx` | `runTests` (submissão do formulário, lista de sugestões, seleção de etapa, parecer sem sugestões e estado de erro) |
| `UC-OBR-004-C01`, `UC-OBR-004-C03` | E2E (Playwright) | `web/tests/e2e/timeline.spec.ts` | `exibe a trilha de etapas da obra e permite indicar atraso com IA`, `exibe parecer descritivo da IA quando não houver etapas para adiantar` |
