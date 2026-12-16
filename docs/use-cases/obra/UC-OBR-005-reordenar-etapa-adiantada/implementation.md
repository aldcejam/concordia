# Implementação Técnica — UC-OBR-005 (Reordenar Etapa Adiantada na Trilha da Obra)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada UI (Página e Modal) | `web/src/pages/TimelinePage.tsx`, `web/src/components/molecules/SugestaoAtrasoModal/SugestaoAtrasoModal.tsx` | `TimelinePage.handleEscolherEtapa()`, `SugestaoAtrasoModal` | Dispara a mutação de reordenação, registra o vínculo de adiantamento no estado da página, fecha o modal e recarrega a query de etapas |
| Cliente HTTP Gerado | `web/src/api/generated/obras/obras.ts` | `reordenarEtapa()`, `useReordenarEtapa()` | Envia `POST /api/obras/{id}/reordenar-etapa` |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/ObraController.java` | `ObraController.reordenarEtapa()` | Recebe `POST /api/obras/{id}/reordenar-etapa` com `@Valid ReordenarEtapaRequest` e retorna `List<EtapaResponse>` |
| DTO REST | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/ReordenarEtapaRequest.java` | `ReordenarEtapaRequest` | Record com `@NotNull UUID etapaAtrasadaId` e `@NotNull UUID etapaAdiantadaId` |
| Aplicação / Template Method | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/ObraService.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/hot/reprogramacao/VerificadorAtrasosERecomendacao.java`, `api/chronos-framework/src/main/java/br/com/chronos/entities/hierarquia/Cronograma.java` | `ObraService.reordenarEtapa()`, `VerificadorAtrasosERecomendacao.aplicarAdiantamento()`, `Cronograma.moverParaLogoApos()` | Valida no núcleo que a etapa escolhida não é a própria atrasada, não está iniciada (`estaIniciada()`) e é candidata independente no DAG; calcula `(posAtrasada + proximaPosicao) / 2.0`, realinha `pai`/`macroetapa`, salva via `IRepositorioProjeto` e retorna `CronogramaObraService.listarEtapas(obraId)` |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - `POST /api/obras/{id}/reordenar-etapa` recebe `ReordenarEtapaRequest` (`etapaAtrasadaId`, `etapaAdiantadaId`) e retorna `200 OK` com `List<EtapaResponse>` já ordenada pela nova posição.
2. **Controle Transacional e Persistência:**
   - `ObraService.reordenarEtapa()` executa sob `@Transactional` e delega a `VerificadorAtrasosObra.aplicarAdiantamento(obraId, etapaAtrasadaId, etapaAdiantadaId)` (método `final` herdado de `VerificadorAtrasosERecomendacao`).
   - O template carrega a obra e localiza `atrasada` e `escolhida` pelo `AcessoProjeto` (sobre `IRepositorioProjeto`), recusa com `ConflitoException` (HTTP `409`) se a escolhida for a própria atrasada, já estiver iniciada (`estaIniciada()`) ou não constar em `GerenciadorDependencias.buscarCandidatasIndependentes(atrasada)`, executa o hook `validarAdiantamento(atrasada, escolhida)`, calcula `novaPosicao = (posAtrasada + proximaPosicao) / 2.0`, invoca `escolhida.moverParaLogoApos(atrasada, novaPosicao)` e salva via `AcessoProjeto`.
   - Ao final, `ObraService.reordenarEtapa()` retorna `CronogramaObraService.listarEtapas(obraId)`.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Atualização Conjunta de Posição e Macroetapa:** Nunca altere apenas a `posicao` sem chamar `AtividadeObra.moverParaLogoApos(atrasada, novaPosicao)`, que também troca o pai na árvore e copia a `macroetapa` da atrasada. Como a `TimelinePage` agrupa as etapas por macroetapa e subetapa, manter a `macroetapa` antiga impediria que uma etapa adiantada de outro grupo aparecesse visualmente ao lado da etapa atrasada.

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Gestor as Engenheiro / Gestor
    participant Page as TimelinePage / SugestaoAtrasoModal
    participant API as ObraController
    participant Svc as ObraService
    participant Ver as VerificadorAtrasosObra (template do núcleo)
    participant Item as AtividadeObra
    participant DB as PostgreSQL

    Gestor->>Page: Clica em "Adiantar esta Etapa"
    Page->>API: POST /api/obras/{id}/reordenar-etapa
    API->>Svc: reordenarEtapa(obraId, etapaAtrasadaId, etapaAdiantadaId)
    Svc->>Ver: aplicarAdiantamento(obraId, atrasadaId, escolhidaId)
    Ver->>Ver: Travas do núcleo + validarAdiantamento (hook)
    Ver->>Ver: Calcula novaPosicao = (posAtrasada + proximaPosicao) / 2.0
    Ver->>Item: moverParaLogoApos(atrasada, novaPosicao)
    Ver->>DB: UPDATE cronograma (posicao, id_pai) e atividade_obra (macroetapa)
    Svc-->>API: listarEtapas(obraId)
    API-->>Page: 200 OK (List<EtapaResponse>)
    Page-->>Gestor: Fecha modal, atualiza trilha e exibe selo "Adiantada via IA"
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-005-C01`, `RN-OBR-005` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceReordenacaoTest.java` | `deveReordenarEtapaParaFicarLogoAposEtapaAtrasada` |
| `UC-OBR-005-C04`, `RN-OBR-003`, `RN-OBR-005` | Unitário (Backend) | `api/chronos-framework/src/test/java/br/com/chronos/ChronosFrameworkTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/hot/RegrasDominioObraTest.java` | `adiantamentoExigeCandidataIndependenteENaoIniciada`, `naoAdiantaEtapaDependenteDaAtrasadaOuComPredecessoraPendente` |
| `UC-OBR-005-C01`, `RN-OBR-005` | Componente (Frontend) | `web/src/tests/SugestaoAtrasoModal.component.test.tsx` | `ao clicar em "Adiantar esta Etapa" em uma sugestão aciona o callback onEscolherEtapa` |
| `UC-OBR-005-C01`, `RN-OBR-005` | E2E (Playwright) | `web/tests/e2e/timeline.spec.ts` | `ao escolher etapa sugerida pela IA posiciona logo apos a etapa atrasada` |
