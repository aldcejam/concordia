# Visão de Arquitetura — Concordia

## 1. Introdução e Objetivos

O **Concordia** é uma plataforma de gestão de obras, orçamentos analíticos/sintéticos e acompanhamento físico-financeiro que transforma planilhas orçamentárias (SINAPI e Estruturas Analíticas de Projeto — EAP) em uma trilha de execução interativa, tátil e orientada por dependências construtivas (`FI`, `II`, `FF`), com suporte a reprogramação assistida por Inteligência Artificial.

### Atributos de Qualidade Prioritários

| Prioridade | Atributo de Qualidade | Cenário Concreto no Sistema |
| --- | --- | --- |
| 1 | **Integridade de Domínio e Consistência Financeira** | Toda importação de planilha (`UC-OBR-001`), reordenação de trilha (`UC-OBR-005`) e alteração de dependências (`UC-OBR-006`) executa em transação ACID, com aritmética monetária em `BigDecimal` e validação de invariantes no domínio. |
| 2 | **Resiliência e Degradação Elegante (Graceful Degradation)** | A análise de atraso (`UC-OBR-004`) opera mesmo sem conectividade externa ou sem chave de API da OpenRouter/OpenAI, recorrendo automaticamente ao algoritmo determinístico local (`RN-OBR-003`). |
| 3 | **Usabilidade em Campo e Clareza Visual** | A interface web traduz a árvore da EAP e o grafo de dependências em uma trilha visual estilo Duolingo (`TimelinePage`), com componentes estruturados em Atomic Design. |
| 4 | **Rastreabilidade Contratual** | Os contratos HTTP entre `api/` e `web/` seguem a especificação OpenAPI 3.1 (`api/openapi.yaml`), com geração automatizada do cliente TypeScript via Orval (`web/orval.config.ts`) e erros estruturados segundo a RFC 7807 (`ProblemDetail`). |

---

## 2. Restrições Arquiteturais

| Restrição | Descrição |
| --- | --- |
| **Stack Backend** | Java 25, Spring Boot 4.1.1, Spring Data JPA / Hibernate, Spring Security, Bean Validation, MapStruct 1.6.3, Apache POI (`poi-ooxml` 5.4.1) e PostgreSQL 17 (`postgres:17-alpine`). |
| **Stack Frontend** | React 18.3, TypeScript 5.7, Vite 6.0, Tailwind CSS puro (sem Radix/shadcn), Lucide React, React Router v6, TanStack Query v5, Orval 8.2 e Storybook 10.6. |
| **Isolamento de Pacotes** | Separação explícita entre o núcleo reutilizável `br.com.chronos.*` (Composite de hierarquia, grafo de precedências, Template Methods (inclusive o da importação), Strategy interfaces e Factory), o domínio específico `br.com.concordia.obra.domain.*` (instanciação `Obra`, `ItemObraSinapi`, estratégias `RegraFinanceiraObra` e `RecomendacaoCanteiroObra`, importadores SINAPI/CSV e serviços de catálogo) e `br.com.concordia.obra.infra.*` (controllers REST, configuração `ConcordiaChronosConfig`, parsers POI/CSV, adaptadores Spring Data e cliente de IA). |

---

## 3. Contexto do Sistema (C4 Nível 1)

```mermaid
flowchart LR
    Eng["Engenheiro / Gestor de Obras"]
    CLI["Operador CLI (Script Python)"]
    Concordia["Sistema Concordia (Web + API)"]
    OpenRouter["Provedor de IA (OpenRouter / OpenAI API)"]

    Eng -->|"Importa planilhas .xlsx/.xls, registra medições, configura dependências e reprograma etapas"| Concordia
    CLI -->|"Sincroniza etapas da planilha analítica via HTTP REST (importar-orcamento-xlsx.py)"| Concordia
    Concordia -->|"Solicita sugestões de adiantamento de etapas via HTTPS (/chat/completions)"| OpenRouter
```

---

## 4. Visão de Containers e Componentes (C4 Nível 2)

```mermaid
flowchart TD
    subgraph Browser["Navegador do Usuário"]
        SPA["SPA Frontend (React 18 + Vite + Tailwind CSS)\nPorta 5173 (dev) / 3000 (Docker)"]
    end

    subgraph Backend["Aplicação Backend (Java 25 / Spring Boot)"]
        Controllers["Camada HTTP / Controllers + GlobalExceptionHandler\nbr.com.concordia.obra.infra.*"]
        Parsers["Parsers de Planilha (OrcamentoPlanilhaParser / ObraCsvParser)\nbr.com.concordia.obra.infra.obra.{planilha,csv}"]
        Domain["Núcleo de Domínio (Obra, GrafoDependencias, RegraLiberacao, Services)\nbr.com.concordia.obra.domain.*"]
        Repos["Adaptadores de Persistência (*RepositoryImpl + SpringData*Repository)\nbr.com.concordia.obra.infra.*.repositories"]
        IaAdapter["Adaptador HTTP de IA (OpenAiReprogramacaoClient)\nbr.com.concordia.obra.infra.ia.client"]
    end

    subgraph Data["Persistência Local"]
        PG[("PostgreSQL 17\nDatabase: concordia (Porta 5432)")]
    end

    ExtIA["OpenRouter / OpenAI API\nHTTPS"]

    SPA -->|"JSON / Multipart HTTP (/api/**)"| Controllers
    Controllers --> Parsers
    Controllers --> Domain
    Domain --> Repos
    Repos -->|"Spring Data JPA / Hibernate"| PG
    Domain -->|"IaReprogramacaoClient (Port)"| IaAdapter
    IaAdapter -->|"POST /chat/completions"| ExtIA
```

### Responsabilidades dos Containers e Módulos

| Container / Módulo | Caminho no Repositório | Responsabilidade Principal |
| --- | --- | --- |
| **SPA Frontend (`web`)** | `web/src/pages/` | Renderiza a página de importação (`ImportarObraPage.tsx`), a trilha gamificada (`TimelinePage.tsx`) e a configuração de dependências (`DependenciasPage.tsx`), gerenciando cache assíncrono com TanStack Query. |
| **Design System (`web`)** | `web/src/components/` e `web/src/system-design/` | Biblioteca de componentes reutilizáveis (`atoms/`, `molecules/`, `organisms/`, `templates/`) documentada e testada no Storybook (`SystemDesignOverview.stories.tsx`). |
| **Infraestrutura HTTP & Parsers (`api`)** | `api/src/main/java/br/com/concordia/obra/infra/` | Recebe requisições REST, valida DTOs, instancia os singletons do ChronosFramework em `ConcordiaChronosConfig`, converte planilhas `.xlsx`/`.xls`/`.csv`, padroniza erros em `ProblemDetail` (`GlobalExceptionHandler`) e implementa portas de repositório e de IA (`OpenAiReprogramacaoClient`). |
| **Núcleo ChronosFramework (`api`)** | `api/chronos-framework/src/main/java/br/com/chronos/` | Núcleo frozen independente de domínio: hierarquia Composite (`Projeto`, `ComponenteCronograma`, `GrupoEtapas`, `RecursoEtapa`, `MedicaoEtapa`), grafo de dependências (`DependenciaEtapa`, `GrafoDependencias`, `RegraLiberacao`), fluxos Template Method (`GerenciadorMedicoes`, `VerificadorAtrasosERecomendacao`, `ImportadorCronograma`), `GerenciadorCronograma` (que também cadastra, lista, atualiza e remove dependências, recusando autodependência, vínculo repetido, ciclo e desfasamento fora de ±365 dias igualmente para as três aplicações) e hot spots (`RegraCalculoProgresso`, `RegraRecomendacaoAdiantamento`, `FabricaCronograma`). |
| **Domínio (`api`)** | `api/src/main/java/br/com/concordia/obra/domain/` | Instancia os pontos flexíveis do Concordia (`Obra`, `ItemObraSinapi`, `RegraFinanceiraObra`, `RecomendacaoCanteiroObra`, `ImportadorPlanilhaSinapi`, `ImportadorEapCsv`, `FabricaCronogramaObra`) e mantém os contextos de `Composicao`, `Insumo` e `Empresa`. |
| **Banco Relacional (`postgres`)** | `compose.yaml` e `api/src/main/resources/db/migration/` | Armazena entidades transacionais do catálogo, empresas, obras, árvore da EAP, etapas, medições e grafo de dependências. |

---

## 5. Modelo Estrutural de Entidades do Domínio

O diagrama abaixo reflete o modelo implementado em `api/src/main/java/br/com/concordia/obra/domain/` (alinhado com `api/docs/entidades.mmd`):

```mermaid
classDiagram
    class Empresa {
        +UUID id
        +String nome
        +String cnpj
        +String razaoSocial
    }

    class Projeto {
        <<abstract>>
        +UUID id
        +String descricao
        +StatusProjeto status
        +Integer nivelMaximoFilhos
    }

    class Obra {
        +UnidadeFederativa uf
        +ZoneId fusoHorario
    }

    class ComponenteCronograma {
        <<abstract>>
        +UUID id
        +String nome
        +String codigoEap
        +Double posicao
    }

    class GrupoEtapas {
        +BigDecimal progressoConsolidado
    }

    class RecursoEtapa {
        <<abstract>>
        +String descricao
        +OffsetDateTime inicio
        +OffsetDateTime fim
        +Integer prazoEsperadoDias
        +percentualAtual() BigDecimal
    }

    class ItemObraSinapi {
        +String codigoComposicao
        +BigDecimal quantidadeOrcada
        +BigDecimal valorTotalOrcado
    }

    class MedicaoEtapa {
        +UUID id
        +BigDecimal percentualExecutado
        +BigDecimal quantidadeExecutada
        +String motivoAtraso
        +Integer diasAtraso
        +OffsetDateTime registradaEm
    }

    class DependenciaEtapa {
        +UUID id
        +TipoDependencia tipo
        +int desfasamentoDias
        +boolean obrigatoria
    }


    Projeto <|-- Obra
    Projeto "1" *-- "*" ComponenteCronograma : componentes
    ComponenteCronograma <|-- GrupoEtapas
    ComponenteCronograma <|-- RecursoEtapa
    GrupoEtapas "0..1" *-- "*" ComponenteCronograma : filhos
    RecursoEtapa <|-- ItemObraSinapi
    Empresa "0..1" <-- "*" Obra : empresaContratada
    RecursoEtapa "1" *-- "*" MedicaoEtapa : medicoes
    Projeto "1" *-- "*" DependenciaEtapa : dependencias
    DependenciaEtapa "*" --> "1" RecursoEtapa : predecessora
    DependenciaEtapa "*" --> "1" RecursoEtapa : sucessora
```

---

## 6. Conceitos Transversais (Cross-Cutting Concerns)

1. **Tratamento Padronizado de Erros (RFC 7807 Problem Details):**
   - `GlobalExceptionHandler` (`api/src/main/java/br/com/concordia/obra/infra/common/interceptors/GlobalExceptionHandler.java`) intercepta exceções de domínio e validação e produz respostas JSON `ProblemDetail`:
     - `MethodArgumentNotValidException` → `400 Bad Request` (`title: "Erro de Validação de Dados"`, propriedade `invalidFields`).
     - `IllegalArgumentException` → `400 Bad Request` (`title: "Requisição Inválida"`).
     - `EntityNotFoundException` → `404 Not Found` (`title: "Recurso Não Encontrado"`).
     - `ConflitoException` → `409 Conflict` (`title: "Conflito"`).
     - `PlanilhaInvalidaException` → `422 Unprocessable Content` (`title: "Planilha Inválida"`, propriedade `erros`).
     - `MaxUploadSizeExceededException` → `413 Content Too Large` (`title: "Arquivo Muito Grande"`).
   - No frontend, `ensureOk` e `problemMessage` (`web/src/services/apiProblem.ts`) decodificam `ProblemDetail` em `ApiProblemError` para exibição estruturada nos componentes de UI.
2. **Segurança e CORS:**
   - `SecurityConfig` (`api/src/main/java/br/com/concordia/obra/infra/common/configs/SecurityConfig.java`) desabilita CSRF para a API stateless e libera `permitAll()` nas rotas REST na configuração atual.
3. **Documentação Viva da API e de Componentes:**
   - Especificação OpenAPI 3.1 gerada e sincronizada em `api/openapi.yaml` (Swagger UI em `/swagger` no perfil `dev`).
   - Catálogo de componentes Atomic Design mantido no Storybook (`web/src/system-design/SystemDesignOverview.stories.tsx`) com suporte ao servidor MCP em `http://localhost:6006/mcp`.

---

## 7. Decisões Arquiteturais (ADRs)

- [ADR-001 — Separação entre Domínio e Infraestrutura com Ports & Adapters](../adr/ADR-001-separacao-dominio-infraestrutura-ports-adapters.md)
- [ADR-002 — Reprogramação Assistida por IA com Fallback Determinístico Local](../adr/ADR-002-reprogramacao-assistida-por-ia-com-fallback-local.md)
- [ADR-003 — Trilha Gamificada em Atomic Design e Cliente HTTP Tipado por OpenAPI](../adr/ADR-003-trilha-gamificada-atomic-design-cliente-openapi.md)
- [ADR-004 — Modelagem de Grafo de Dependências Construtivas (DAG) e Reordenação Fracionária](../adr/ADR-004-modelagem-grafo-dependencias-eap.md)

---

## 8. Riscos e Dívidas Técnicas Arquiteturais

| Risco / Dívida Técnica | Impacto | Mitigação Atual / Planejada |
| --- | --- | --- |
| **Autenticação aberta (`permitAll`) em `SecurityConfig`** | Qualquer cliente com acesso de rede à porta `8080` pode modificar dados de obras e catálogos. | Restrito atualmente a ambientes locais/homologação; planejada introdução de autenticação e controle de acesso por empresa. |
| **Chamada HTTP externa para IA dentro de `@Transactional(readOnly = true)`** | Em `SugestaoAdiantamentoService.analisarAtraso()`, a transação de leitura permanece aberta durante a chamada ao `OpenAiReprogramacaoClient` (timeout de até 30s). | Separar a leitura de dados da obra/etapas da chamada HTTP externa a `IaReprogramacaoClient`. |
