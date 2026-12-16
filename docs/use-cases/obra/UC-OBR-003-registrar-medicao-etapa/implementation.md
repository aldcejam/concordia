# Implementação Técnica — UC-OBR-003 (Registrar Medição e Apontar Atraso em Etapa)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/ObraController.java` | `ObraController.registrarMedicao()` | Recebe `POST /api/obras/{id}/etapas/{etapaId}/medicoes`, valida `@Valid MedicaoRequest` e delega ao serviço |
| DTO de Entrada | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/MedicaoRequest.java` | `MedicaoRequest` | Valida limites de `percentualExecutado` (`0`..`100`), `quantidadeExecutada` (`>= 0`), tamanhos de `observacao` (1000) e `motivoAtraso` (500) e `diasAtraso` (`>= 0`) |
| Aplicação / Template Method | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/ObraService.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/hot/medicao/GerenciadorMedicoes.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/medicao/GerenciadorMedicoesObra.java` | `ObraService.registrarMedicao()`, `GerenciadorMedicoes.registrarMedicao()` | Executa o template frozen de medição (carrega via `IRepositorioProjeto`, valida e calcula via `RegraFinanceiraObra`, verifica bloqueio por `GerenciadorDependencias`, propaga avanço, salva e detecta atraso) e retorna `CronogramaObraService.buscarEtapaPorId()` |
| Domínio | `api/chronos-framework/src/main/java/br/com/chronos/entities/hierarquia/Atividade.java`, `api/chronos-framework/src/main/java/br/com/chronos/entities/Medicao.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/dependencias/RegraLiberacao.java` | `Atividade.registrarMedicao()`, `Atividade.obterPercentualAtual()`, `Atividade.estaIniciada()`, `Medicao`, `RegraLiberacao.estaSatisfeita()` | Cria instância de `Medicao` com `OffsetDateTime.now()`, adiciona à coleção ordenada `medicoes` e expõe o percentual e quantidade correntes |
| Componente UI (Design System) | `web/src/components/organisms/StageDetailsDrawer/StageDetailsDrawer.tsx` | `StageDetailsDrawer` | Gaveta lateral para ajuste de percentual via slider/botões rápidos e reporte de impedimento com callbacks `onSaveMeasurement` e `onReportImpediment` |
| Cliente HTTP Gerado | `web/src/api/generated/obras/obras.ts` | `registrarMedicao()`, `useRegistrarMedicao()` | Funções e hooks gerados pelo Orval para `POST /api/obras/{id}/etapas/{etapaId}/medicoes` |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - `POST /api/obras/{id}/etapas/{etapaId}/medicoes` recebe um JSON correspondente a `MedicaoRequest`.
   - Bean Validation garante `@NotNull`, `@DecimalMin("0")`, `@DecimalMax("100")` para `percentualExecutado` e `@NotNull`, `@DecimalMin("0")` para `quantidadeExecutada`.
2. **Controle Transacional e Persistência:**
   - `ObraService.registrarMedicao()` executa dentro de `@Transactional` e delega a `GerenciadorMedicoesObra.registrarMedicao(obraId, etapaId, input)` (método `final` de `GerenciadorMedicoes`).
   - O template carrega `ProjetoObra` e localiza `AtividadeObra` pelo `AcessoProjeto` (sobre `IRepositorioProjeto`, com conversão checada), valida e calcula o percentual via `RegraFinanceiraObra`, e quando `Atividade.indicaExecucao(percentual, quantidade)` é verdadeiro (critério fixo do núcleo), consulta `GerenciadorDependencias.validarPrecedencias(atividade)` e lança `ConflitoException` antes de tocar na entidade.
   - Registra `Medicao` em `Atividade.registrarMedicao(...)`, propaga o avanço na árvore Composite (`propagarAvanco`), salva via `AcessoProjeto` e executa `detectarAtraso()`.
   - Ao final, `ObraService.registrarMedicao()` retorna `CronogramaObraService.buscarEtapaPorId(obraId, etapaId)`.
3. **Eventos e Processamento Assíncrono:**
   - Não há mensageria. O desbloqueio de etapas sucessoras não exige atualização física nas linhas das sucessoras porque o campo `bloqueada` e a satisfação de cada vínculo são calculados sob demanda a partir de `predecessora.obterPercentualAtual()` em `RegraLiberacao.estaSatisfeita()`.
4. **Tratamento de Falhas e Retentativas:**
   - `ConflitoException` é convertida por `GlobalExceptionHandler.handleConflito()` (`api/api-runtime/src/main/java/br/com/concordia/shared/interceptors/GlobalExceptionHandler.java`) em `ProblemDetail` HTTP `409 Conflict`.
   - `EntityNotFoundException` é convertida em HTTP `404 Not Found`.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Medição Só pela Atividade:** Nunca instancie `Medicao` diretamente; utilize exclusivamente `Atividade.registrarMedicao(...)` (chamado pelo template `GerenciadorMedicoes`) para garantir o vínculo bidirecional, o preenchimento de `registradaEm` e a propagação do avanço na árvore.
- **Ordem do Histórico de Medições:** `Atividade.medicoes` utiliza `@OrderBy("registradaEm ASC")` e `Atividade.obterPercentualAtual()` lê sempre o último elemento (`medicoes.get(medicoes.size() - 1)`). Nunca reordene a lista em memória em ordem decrescente nem remova medições antigas ao registrar uma nova.
- **Verificação de Bloqueio Obrigatória:** Nunca permita persistir `percentualExecutado > 0` sem antes validar `contexto(obra).predecessorasPendentes(etapaId)` (`RN-OBR-002`).

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Usuario as Engenheiro / Fiscal
    participant Controller as ObraController
    participant Service as ObraService
    participant Ger as GerenciadorMedicoesObra (template do núcleo)
    participant Regra as RegraLiberacao
    participant Etapa as AtividadeObra
    participant DB as PostgreSQL

    Usuario->>Controller: POST /api/obras/{id}/etapas/{etapaId}/medicoes
    Controller->>Service: registrarMedicao(obraId, etapaId, MedicaoInput)
    Service->>Ger: registrarMedicao(obraId, etapaId, input)
    Ger->>DB: SELECT projeto/projeto_obra, cronograma/atividade_obra, dependencia (via AcessoProjeto)
    alt Atividade.indicaExecucao(percentual, quantidade)
        Ger->>Regra: estaSatisfeita(tipo, percentualPredecessora) para vínculos obrigatórios
    end
    alt Possui predecessora obrigatória pendente
        Ger-->>Service: ConflitoException (mensagemBloqueio da obra)
        Service-->>Controller: ConflitoException
        Controller-->>Usuario: 409 Conflict (ProblemDetail)
    else Etapa liberada (ou medição sem execução)
        Ger->>Etapa: registrarMedicao(percentual, quantidade, obs, motivoAtraso, diasAtraso)
        Etapa-->>Ger: Medicao criada
        Ger->>Etapa: propagarAvanco(regraProgresso)
        Ger->>DB: INSERT medicao
        Ger-->>Service: ComprovanteMedicao
        Service-->>Controller: EtapaOutput atualizado
        Controller-->>Usuario: 200 OK (EtapaResponse)
    end
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-003-C01`, `RN-OBR-002` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `bloqueiaSucessoraAteAPredecessoraConcluir`, `inicioInicioLiberaQuandoAPredecessoraComeca` |
| `UC-OBR-003-C03`, `RN-OBR-002` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `recusaMedicaoDeEtapaBloqueada` |
| `UC-OBR-003-C01`, `UC-OBR-003-C02` | Componente (Frontend) | `web/src/tests/StageDetailsDrawer.component.test.tsx`, `web/src/tests/m2_drawer_stress.test.tsx`, `web/src/tests/m2_empirical_challenge.test.tsx` | `changing slider range updates progress and live executed quantity`, `clicking "Salvar Medição" invokes callbacks with calculated quantity and displays success message`, `expands impediment form, validates input, and submits with onReportImpediment callback` |

Não há teste automatizado de integração HTTP (MockMvc) cobrindo `UC-OBR-003-C04` (validação Bean Validation de `MedicaoRequest`) e `UC-OBR-003-C05` (etapa inexistente).
