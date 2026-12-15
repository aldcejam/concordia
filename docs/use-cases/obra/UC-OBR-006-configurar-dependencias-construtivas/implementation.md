# Implementação Técnica — UC-OBR-006 (Configurar Dependências Construtivas entre Etapas)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada UI (Página) | `web/src/pages/DependenciasPage.tsx` | `DependenciasPage` | Orquestra a seleção de etapas, edição de vínculos e matriz de dependências na rota `/obras/:obraId/dependencias` |
| Organismos e Moléculas UI | `web/src/components/organisms/EtapaNavigator/EtapaNavigator.tsx`, `web/src/components/organisms/DependencyEditor/DependencyEditor.tsx`, `web/src/components/organisms/DependencyTable/DependencyTable.tsx`, `web/src/components/molecules/EtapaPicker/EtapaPicker.tsx`, `web/src/components/molecules/DependencyLinkItem/DependencyLinkItem.tsx` | `EtapaNavigator`, `DependencyEditor`, `DependencyTable`, `EtapaPicker`, `DependencyLinkItem` | Navegação lateral de etapas com filtro, formulário de adição de predecessora, edição/remoção de vínculos e matriz global |
| Cliente HTTP Gerado | `web/src/api/generated/dependências/dependências.ts`, `web/src/services/apiProblem.ts` | `listarDependencias()`, `criarDependencia()`, `atualizarDependencia()`, `removerDependencia()`, `ensureOk()` | Comunicação REST com `/api/obras/{id}/dependencias` e conversão de erros HTTP 4xx/409 em `ApiProblemError` |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/CronogramaObraController.java` | `CronogramaObraController.listarDependencias()`, `criarDependencia()`, `atualizarDependencia()`, `removerDependencia()` | Endpoints REST em `/api/obras/{id}/dependencias`; só fala com o `CronogramaObraService` |
| DTOs REST | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/DependenciaRequest.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/DependenciaParcialRequest.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/DependenciaResponse.java` | `DependenciaRequest`, `DependenciaParcialRequest`, `DependenciaResponse` | Contratos de requisição e resposta com validações `@NotNull`, `@Min(-365)` e `@Max(365)` |
| Aplicação (service estrutural) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/CronogramaObraService.java` | `CronogramaObraService.listarDependencias()`, `criarDependencia()`, `atualizarDependencia()`, `removerDependencia()` | Carrega a obra (via `GerenciadorCronograma.buscarProjeto`) e as etapas (pertencimento à obra, 404) e delega ao `GerenciadorCronograma`; não valida o vínculo por conta própria |
| Frozen spot (framework) | `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/criacao/GerenciadorCronograma.java`, `api/chronos-framework/src/main/java/br/com/chronos/entities/dependencia/valueobjects/GrafoDependencias.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/dependencias/RegraLiberacao.java` | `GerenciadorCronograma.cadastrarDependencia()`, `listarDependencias()`, `buscarDependencia()`, `atualizarDependencia()`, `removerDependencia()`, `GrafoDependencias.detectarCicloAoAdicionar()`, `RegraLiberacao.estaSatisfeita()` | Aplica os padrões (FI, 0 dias, obrigatória) e recusa autodependência, vínculo repetido, ciclo (BFS) e desfasamento fora de ±`DESFASAMENTO_MAXIMO_DIAS` (365) antes de persistir; a mesma regra vale para DevFlow e ThesisFlow |
| Entidade e Persistência | `api/chronos-framework/src/main/java/br/com/chronos/entities/dependencia/Dependencia.java`, `api/chronos-framework/src/main/java/br/com/chronos/port/IDependenciaRepository.java`, `api/chronos-framework/src/main/java/br/com/chronos/infra/repositories/DependenciaRepositoryImpl.java`, `api/api-runtime/src/main/resources/db/migration/V4__chronos_framework.sql`, `api/api-runtime/src/main/resources/db/migration/V8__chronos_nomenclatura_generica.sql` | `Dependencia`, `IDependenciaRepository`, `DependenciaRepositoryImpl` | Persistência JPA na tabela `dependencia` (renomeada de `dependencia_etapa` na V8), com unicidade do par predecessora/sucessora e checagem de atividades distintas |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - `GET /api/obras/{id}/dependencias` → `200 OK` (`List<DependenciaResponse>`)
   - `POST /api/obras/{id}/dependencias` → `201 Created` (`DependenciaResponse`)
   - `PATCH /api/obras/{id}/dependencias/{dependenciaId}` → `200 OK` (`DependenciaResponse`)
   - `DELETE /api/obras/{id}/dependencias/{dependenciaId}` → `204 No Content`
2. **Controle Transacional e Persistência:**
   - `CronogramaObraService.criarDependencia()` executa sob `@Transactional`. Carrega a obra via `GerenciadorCronograma.buscarProjeto()` e o mapa de etapas (`etapasPorId(obra)`), recusa com `404` a etapa que não pertence à obra e chama `GerenciadorCronograma.cadastrarDependencia(obra, predecessora, sucessora, tipo, desfasamentoDias, obrigatoria)`.
   - O `GerenciadorCronograma` (frozen spot do ChronosFramework) aplica os padrões (sem tipo: `FI`; sem desfasamento: `0`; sem obrigatoriedade: obrigatória) e recusa, nesta ordem: autodependência (`IllegalArgumentException`, HTTP `400`), desfasamento fora de ±`DESFASAMENTO_MAXIMO_DIAS` = 365 (`400`), vínculo repetido (`ConflitoException`, `409`) e ciclo. Para o ciclo, monta `GrafoDependencias` com as arestas existentes e executa `detectarCicloAoAdicionar(predecessoraId, sucessoraId)`; se houver caminho, lança `ConflitoException` (`409`) com a mensagem "Vínculo recusado: criaria um ciclo no cronograma (A → B → C)…", rotulando cada atividade pelo código ou pelo nome.
   - Caso contrário, persiste a `Dependencia` via `IDependenciaRepository.save(dependencia)`. No banco, a tabela `dependencia` garante em nível relacional predecessora ≠ sucessora e a unicidade do par.
   - `CronogramaObraService.atualizarDependencia()` e `removerDependencia()` delegam a `GerenciadorCronograma.atualizarDependencia()` (altera só o que vier preenchido, revalidando o desfasamento) e `removerDependencia()`; ambos localizam o vínculo por `buscarDependencia(projetoId, dependenciaId)`. `listarDependencias()` lê por `GerenciadorCronograma.listarDependencias()` e ordena pela posição das etapas.
3. **Eventos e Processamento Assíncrono:**
   - Na UI (`DependenciasPage.tsx`), após criar, atualizar ou remover uma dependência, o callback `invalidate()` invalida simultaneamente as queries `getListarDependenciasQueryKey(obraId)` e `getListarEtapasQueryKey(obraId)` para sincronizar o status `bloqueada` das etapas.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Detecção de Ciclo Antes do `save`:** Nunca remova a chamada a `GrafoDependencias.detectarCicloAoAdicionar()` em `GerenciadorCronograma.cadastrarDependencia()` nem volte a validar o vínculo no `CronogramaObraService`: a regra é do frozen spot e vale para as três aplicações. O banco relacional impede apenas autodependência direta (`A -> A`) e duplicidade de par, mas não detecta ciclos de 2 ou mais saltos (`A -> B -> A` ou `A -> B -> C -> A`).
- **Verificação de Pertencimento à Obra no `PATCH` e `DELETE`:** Em `GerenciadorCronograma.buscarDependencia(projetoId, dependenciaId)`, mantenha sempre o filtro `.filter(d -> d.getProjeto().getId().equals(projetoId))` para impedir alteração ou exclusão de dependências pertencentes a outra obra.

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Gestor as Engenheiro / Gestor
    participant Page as DependenciasPage (Web)
    participant API as CronogramaObraController
    participant Svc as CronogramaObraService
    participant Ger as GerenciadorCronograma (frozen spot)
    participant Grafo as GrafoDependencias
    participant DB as PostgreSQL (dependencia)

    Gestor->>Page: Seleciona predecessora, tipo e clica em "Vincular predecessora"
    Page->>API: POST /api/obras/{id}/dependencias
    API->>Svc: criarDependencia(obraId, DependenciaInput)
    Svc->>DB: SELECT obra e etapas
    Svc->>Ger: cadastrarDependencia(obra, predecessora, sucessora, tipo, desfasamentoDias, obrigatoria)
    Ger->>Ger: recusa autodependência e desfasamento fora de ±365 (400)
    Ger->>DB: SELECT dependencia do projeto (recusa par repetido, 409)
    Ger->>Grafo: detectarCicloAoAdicionar(predecessoraId, sucessoraId)
    alt Ciclo detectado
        Grafo-->>Ger: Optional.of([sucessora, ..., predecessora, sucessora])
        Ger-->>Svc: ConflitoException ("Vínculo recusado: criaria um ciclo no cronograma (...)")
        Svc-->>API: ConflitoException
        API-->>Page: 409 Conflict (ProblemDetail)
        Page-->>Gestor: Exibe alerta "Vínculo não salvo" com o caminho do ciclo
    else Grafo permanece acíclico (DAG)
        Grafo-->>Ger: Optional.empty()
        Ger->>DB: INSERT dependencia
        DB-->>Ger: Dependencia persistida
        Ger-->>Svc: Dependencia
        Svc-->>API: DependenciaOutput
        API-->>Page: 201 Created (DependenciaResponse)
        Page-->>Gestor: Atualiza status de bloqueio e matriz de dependências
    end
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-006-C01`, `RN-OBR-002`, `RN-OBR-004` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java`, `api/chronos-framework/src/test/java/br/com/chronos/services/frozen/criacao/GerenciadorCronogramaDependenciasTest.java` | `cadastraComOsPadroesDoNucleo`, `criaVinculoComPadroesFimInicioObrigatorio`, `bloqueiaSucessoraAteAPredecessoraConcluir`, `inicioInicioLiberaQuandoAPredecessoraComeca` |
| `UC-OBR-006-C02`, `RN-OBR-002` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java`, `api/chronos-framework/src/test/java/br/com/chronos/services/frozen/criacao/GerenciadorCronogramaDependenciasTest.java` | `atualizaSoOQueVierPreenchidoERemove`, `naoEncontraDependenciaDeOutroProjeto`, `atualizaERemoveVinculo`, `vinculoNaoObrigatorioNaoBloqueia` |
| `UC-OBR-006-C03`, `RN-OBR-004` | Unitário (Backend) | `api/chronos-framework/src/test/java/br/com/chronos/dependencias/GrafoDependenciasTest.java`, `api/chronos-framework/src/test/java/br/com/chronos/services/frozen/criacao/GerenciadorCronogramaDependenciasTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `detectaCicloIndiretoEDevolveOCaminho`, `detectaCicloDireto`, `aceitaVinculosParalelosSemCiclo`, `recusaAutodependenciaDuplicataECiclo`, `recusaCicloInformandoOCaminho` |
| `UC-OBR-006-C04`, `UC-OBR-006-C05`, `UC-OBR-006-C06`, `RN-OBR-004` | Unitário (Backend) | `api/chronos-framework/src/test/java/br/com/chronos/services/frozen/criacao/GerenciadorCronogramaDependenciasTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `recusaAutodependenciaDuplicataECiclo`, `limitaODesfasamento`, `recusaVinculoDuplicadoEAutoDependencia`, `recusaDesfasamentoForaDoLimite`, `recusaEtapaDeOutraObra` |
| `UC-OBR-006-C01`, `UC-OBR-006-C02` | Componente (Frontend) | `web/src/tests/Dependencias.component.test.tsx` | `runTests` (`EtapaNavigator`, `EtapaPicker`, `DependencyLinkItem`, `DependencyEditor`, `DependencyTable`) |
| `UC-OBR-006-C01`, `UC-OBR-006-C03` | E2E / Acessibilidade (Playwright) | `web/tests/e2e/dependencias.spec.ts` | `UC06: lista etapas, vínculos e etapas bloqueadas`, `UC06 (passo 3): recusa vínculo que criaria ciclo e exibe o caminho`, `UC06 (passo 4): salva vínculo e atualiza a regra de liberação`, `UC06: trilha mostra o cadeado e a predecessora pendente`, `UC06: tela de dependências sem violações críticas de acessibilidade` |
