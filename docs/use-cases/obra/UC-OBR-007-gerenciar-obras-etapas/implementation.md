# Implementação Técnica — UC-OBR-007 (Gerenciar Cadastro de Obras e Etapas da EAP)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/CronogramaObraController.java` | `CronogramaObraController.criar()`, `buscarPorId()`, `atualizar()`, `atualizarParcial()`, `deletar()`, `listar()`, `criarEtapa()`, `buscarEtapaPorId()`, `atualizarDadosOrcamento()` | Expõe os endpoints REST estruturais de gestão cadastral de obras e etapas em `/api/obras` |
| DTOs e Mappers de Infraestrutura | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/dtos/`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/mappers/IObraInfraMapper.java` | `ObraRequest`, `ObraParcialRequest`, `ObraResponse`, `EtapaRequest`, `EtapaResponse`, `IObraInfraMapper` | Validação de entrada e conversão entre contratos HTTP e DTOs de domínio |
| Aplicação / Domínio | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/CronogramaObraService.java`, `api/chronos-framework/src/main/java/br/com/chronos/services/frozen/criacao/GerenciadorCronograma.java` | `CronogramaObraService.criar()`, `buscarPorId()`, `atualizar()`, `atualizarParcial()`, `deletar()`, `listar()`, `criarEtapa()`, `buscarEtapaPorId()`, `atualizarOrcamentoEtapa()`, `GerenciadorCronograma.*` | Coordenação transacional estrutural de obras e etapas delegando criação, listagem, consulta e remoção ao frozen spot `GerenciadorCronograma` |
| Entidades e Repositórios | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/entities/hierarquia/ProjetoObra.java`, `AtividadeObra.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/repositories/obra/ObraRepositoryImpl.java` | `ProjetoObra`, `AtividadeObra`, `ObraRepositoryImpl` (`IRepositorioProjeto`) | Entidades JPA e adaptador de persistência consumido pelo `GerenciadorCronograma` |
| Cliente HTTP Gerado | `web/src/api/generated/obras/obras.ts` | `criar()`, `consultar()`, `atualizar()`, `atualizarParcial()`, `deletar()`, `listar()`, `criarEtapa()`, `consultarEtapa()`, `atualizarDadosOrcamento()` | Funções e hooks TanStack Query gerados pelo Orval |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - `POST /api/obras` → `201 Created` (`ObraResponse`)
   - `GET /api/obras` → `200 OK` (`List<ObraResponse>`)
   - `GET /api/obras/{id}` → `200 OK` (`ObraResponse`)
   - `PUT /api/obras/{id}` → `200 OK` (`ObraResponse`)
   - `PATCH /api/obras/{id}` → `200 OK` (`ObraResponse`)
   - `DELETE /api/obras/{id}` → `204 No Content`
   - `POST /api/obras/{id}/etapas` → `201 Created` (`EtapaResponse`)
   - `GET /api/obras/{id}/etapas/{etapaId}` → `200 OK` (`EtapaResponse`)
   - `PATCH /api/obras/{id}/etapas/{etapaId}/orcamento` → `200 OK` (`EtapaResponse`)
2. **Controle Transacional e Persistência:**
   - Em `CronogramaObraService.criarEtapa()`, o serviço delega a `GerenciadorCronograma.adicionarAtividade(obraId, request, request.idItemPai())`, que carrega a `ProjetoObra` via `IRepositorioProjeto`, resolve opcionalmente o `Agrupamento` pai, instancia `AtividadeObra` pela `IFabricaCronograma` (`FabricaCronogramaObra`), anexa na árvore e persiste o projeto.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Persistência Estrutural via `GerenciadorCronograma`:** Mantenha criação, consulta, listagem, remoção e anexação de etapas passando por `GerenciadorCronograma` e `IFabricaCronograma`, evitando acesso direto a `IObraRepository` em `CronogramaObraService`.

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Cliente as Gestor / Cliente API
    participant Controller as CronogramaObraController
    participant Service as CronogramaObraService
    participant Ger as GerenciadorCronograma
    participant Fab as FabricaCronogramaObra
    participant DB as PostgreSQL

    Cliente->>Controller: POST /api/obras/{id}/etapas (EtapaRequest)
    Controller->>Service: criarEtapa(id, EtapaInput)
    Service->>Ger: adicionarAtividade(id, EtapaInput, idItemPai)
    Ger->>DB: SELECT projeto, cronograma
    Ger->>Fab: criarAtividade(obra, EtapaInput)
    Ger->>DB: INSERT atividade_obra / cronograma
    Service-->>Controller: EtapaOutput (com pesoPercentual e vínculos)
    Controller-->>Cliente: 201 Created (EtapaResponse)
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-007-C01`, `RN-OBR-001` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceDependenciasTest.java` | `calculaPesoPercentualDaEtapa` |

Não há suíte de testes unitários ou de integração dedicada exclusivamente às operações de `PUT`, `PATCH` e `DELETE` de `ProjetoObra` ou `criarEtapa`/`atualizarOrcamentoEtapa`.
