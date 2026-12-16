# Implementação Técnica — UC-OBR-002 (Visualizar Trilha Gamificada e Etapas da Obra)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada UI (Página) | `web/src/pages/TimelinePage.tsx` | `TimelinePage` | Consulta obras e etapas via TanStack Query, agrupa por macroetapa/subetapa, renderiza a trilha vertical alternada e coordena a abertura do `SugestaoAtrasoModal` |
| Organismos e Átomos do Design System | `web/src/components/organisms/ConstructionTimeline/ConstructionTimeline.tsx`, `web/src/components/organisms/TimelineHeader/TimelineHeader.tsx`, `web/src/components/atoms/TactileNode/TactileNode.tsx`, `web/src/components/molecules/TimelineNodeItem/TimelineNodeItem.tsx`, `web/src/components/molecules/SnakePath/SnakePath.tsx` | `ConstructionTimeline`, `TimelineHeader`, `TactileNode`, `TimelineNodeItem`, `SnakePath` | Implementam o catálogo visual da trilha tátil gamificada com anel SVG de progresso, conectores sinuosos e estados semânticos |
| Cliente HTTP Gerado | `web/src/api/generated/obras/obras.ts` | `useListar()`, `useListarEtapas()` | Hooks TanStack Query gerados pelo Orval para `GET /api/obras` e `GET /api/obras/{id}/etapas` |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/CronogramaObraController.java` | `CronogramaObraController.listar()`, `CronogramaObraController.listarEtapas()`, `CronogramaObraController.buscarEtapaPorId()` | Expõe os endpoints REST de listagem de obras e de etapas com detalhes de orçamento, medições e dependências |
| Aplicação / Domínio | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/CronogramaObraService.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/criacao/GerenciadorCronograma.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/dependencias/RegraLiberacao.java` | `CronogramaObraService.listarEtapas()`, `buscarEtapaPorId()`, `contexto()`, `toEtapaOutput()`, `GerenciadorCronograma.listarProjetos()`, `buscarProjeto()`, `listarDependencias()`, `RegraLiberacao.estaSatisfeita()` | Carrega obras e dependências pelo frozen spot `GerenciadorCronograma`, calcula `pesoPercentual` via `IRegraCalculoProgresso`, monta listas de `predecessoras` e `sucessoras` e avalia `bloqueada` |
| Persistência | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/repositories/obra/ObraRepositoryImpl.java`, `api/chronos-framework/src/main/java/br/com/chronos/infra/repositories/DependenciaRepositoryImpl.java` | `ObraRepositoryImpl` (`IRepositorioProjeto`), `DependenciaRepositoryImpl` (`IDependenciaRepository`) | Carrega o agregado `ProjetoObra` e todas as `Dependencia` da obra |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - `GET /api/obras` retorna `List<ObraResponse>`.
   - `GET /api/obras/{id}/etapas` retorna `List<EtapaResponse>`, contendo os dados de `AtividadeObra` (posição e código na árvore, metadados de execução e orçamento), histórico `medicoes`, `pesoPercentual`, flag `bloqueada` e listas `predecessoras` e `sucessoras` (`VinculoEtapaResponse`).
2. **Controle Transacional e Persistência:**
   - `CronogramaObraService.listar()` e `CronogramaObraService.listarEtapas(UUID obraId)` executam sob `@Transactional(readOnly = true)` (a nível de classe).
   - Em `CronogramaObraService.contexto(ProjetoObra)`, o serviço busca de uma só vez todas as dependências da obra via `GerenciadorCronograma.listarDependencias(obra.getId())`, indexando-as em mapas `porSucessora` e `porPredecessora` para evitar consultas `N+1` ao montar cada `EtapaOutput`.
3. **Eventos e Processamento Assíncrono:**
   - Não há eventos assíncronos. No frontend, `TimelinePage` memoriza (`useMemo`) a árvore `rootGroups` agrupando as etapas pelo primeiro segmento de `codigoEap` (macroetapa) e pelo segundo segmento (`parts[0].parts[1]`, subetapa).
4. **Tratamento de Falhas e Retentativas:**
   - Se `obraId` não existir no backend, `GerenciadorCronograma.buscarProjeto()` lança `EntityNotFoundException` (HTTP `404 Not Found`).
   - Em `TimelinePage`, falhas em `obrasQuery` ou `etapasQuery` renderizam um card com `role="alert"`, mensagem extraída via `problemMessage()` e botão que aciona `obrasQuery.refetch()` e `etapasQuery.refetch()`.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Evite N+1 ao Construir `EtapaOutput`:** Sempre utilize `CronogramaObraService.contexto(obra)` para carregar as dependências da obra em lote antes de converter uma lista de `AtividadeObra` em `EtapaOutput`. Nunca consulte `IDependenciaRepository` dentro do loop de mapeamento de etapas.
- **Ordenação Determinística da Trilha:** A listagem de etapas em `ProjetoObra.getItensSinapi()` ordena por `Cronograma::getPosicao`, pois a reordenação de etapas adiantadas (`UC-OBR-005`) depende de posições fracionárias em `Cronograma.posicao`.
- **Agrupamento de Etapas Adiantadas na UI:** Em `TimelinePage.tsx` (`rootGroups`), quando uma etapa foi adiantada na sessão (`adiantadas[stage.id]`), o agrupamento visual usa `codigoEap` e `macroetapa` da etapa atrasada de referência (`stageAtrasadaRef`) para que a etapa adiantada apareça na mesma subetapa logo após a etapa atrasada. Não remova essa resolução de referência sem garantir que o backend recarregue os dados atualizados.

## 4. Diagramas

```mermaid
stateDiagram-v2
    [*] --> Bloqueada : Possui predecessora obrigatória pendente (RN-OBR-002)
    [*] --> OrcadaSemMedicao : Sem predecessora pendente e percentualExecutado == 0

    Bloqueada --> OrcadaSemMedicao : Predecessoras obrigatórias satisfeitas (FI = 100%, II > 0%)
    OrcadaSemMedicao --> EmAndamento : Registra medição (0% < percentualExecutado < 100%)
    OrcadaSemMedicao --> AdiantadaPelaIa : Selecionada para adiantamento (RN-OBR-003 / RN-OBR-005)
    AdiantadaPelaIa --> EmAndamento : Registra medição (0% < percentualExecutado < 100%)
    EmAndamento --> ComAtraso : Sinaliza atraso/impedimento (diasAtraso > 0)
    ComAtraso --> EmAndamento : Nova medição sem atraso
    OrcadaSemMedicao --> Concluida : Registra medição (percentualExecutado == 100%)
    EmAndamento --> Concluida : Registra medição (percentualExecutado == 100%)
    ComAtraso --> Concluida : Registra medição (percentualExecutado == 100%)
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-002-C01`, `RN-OBR-001` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `calculaPesoPercentualDaEtapa` |
| `UC-OBR-002-C02`, `RN-OBR-002` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `bloqueiaSucessoraAteAPredecessoraConcluir`, `inicioInicioLiberaQuandoAPredecessoraComeca`, `vinculoNaoObrigatorioNaoBloqueia` |
| `UC-OBR-002-C01` | Componente (Frontend) | `web/src/tests/TactileNode.component.test.tsx`, `web/src/tests/m1_empirical_stress.test.tsx` | `runTests` |
| `UC-OBR-002-C01` | E2E / Acessibilidade (Playwright) | `web/tests/e2e/timeline.spec.ts` | `exibe a trilha de etapas da obra e permite indicar atraso com IA`, `não tem violações críticas de acessibilidade na trilha` |
| `UC-OBR-002-C02`, `RN-OBR-002` | E2E (Playwright) | `web/tests/e2e/dependencias.spec.ts` | `UC06: trilha mostra o cadeado e a predecessora pendente` |

Não há teste E2E cobrindo especificamente os cenários `UC-OBR-002-C03` (estado vazio da trilha) e `UC-OBR-002-C04` (erro HTTP ao carregar a trilha na `TimelinePage`).
