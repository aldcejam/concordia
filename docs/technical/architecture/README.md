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
| **Isolamento de Módulos e Pacotes** | Separação física Maven entre o núcleo reutilizável `api/chronos-framework` (`br.com.chronos.*`: Composite de hierarquia, grafo de precedências, `GerenciadorCronograma`, Template Methods `ImportadorCronograma`, `GerenciadorMedicoes` e `VerificadorAtrasosERecomendacao`, Strategy interfaces e Abstract Factory `IFabricaCronograma`), as três aplicações independentes (`api/app-concordia`, `api/app-devflow`, `api/app-thesisflow`, cada uma com `Cronograma*Controller/Service` para a parte estrutural e `*Controller/Service` para importação, medição e reprogramação) e o runtime `api/api-runtime` (`CHRONOS_APLICACAO`). |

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

    subgraph Backend["Aplicação Backend (Java 25 / Spring Boot — Multi-módulo)"]
        Controllers["Camada HTTP / Controllers + GlobalExceptionHandler\nCronogramaObraController · ObraController · EmpresaController"]
        Parsers["Parsers de Planilha (OrcamentoPlanilhaParser / ObraCsvParser)\napp-concordia/infra/parsers/obra/{planilha,csv}"]
        Domain["Serviços e Hot Spots (CronogramaObraService, ObraService, Importador*, RegraFinanceiraObra, RecomendacaoCanteiroObra)\n+ Núcleo ChronosFramework (br.com.chronos)"]
        Repos["Adaptadores de Persistência (*RepositoryImpl + ISpringData*Repository)\nIRepositorioProjeto · IDependenciaRepository"]
        IaAdapter["Adaptador HTTP de IA (OpenAiReprogramacaoClient)\napp-concordia/infra/clients/ia"]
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
| **Núcleo ChronosFramework (`api/chronos-framework`)** | `api/chronos-framework/src/main/java/br/com/chronos/` | Núcleo frozen independente de domínio: hierarquia Composite (`Projeto`, `Cronograma`, `Agrupamento`, `Atividade`, `Medicao`), grafo de dependências (`Dependencia`, `GrafoDependencias`, `RegraLiberacao`), `GerenciadorCronograma<TipoProjeto, TipoAgrupamento, TipoAtividade, TipoDadosProjeto, TipoDadosAtividade>` (ciclo de vida do projeto, árvore com grupos e atividades já tipados, e dependências com recusa de autodependência, duplicata, ciclo e desfasamento fora de ±365 dias), fluxos Template Method (`ImportadorCronograma`, `GerenciadorMedicoes`, `VerificadorAtrasosERecomendacao`, com persistência e tipagem das atividades via `AcessoProjeto` sobre `IRepositorioProjeto`) e hot spots (`IFabricaCronograma`, `IRegraCalculoProgresso`, `IRegraRecomendacaoAdiantamento`). |
| **Aplicação Concordia (`api/app-concordia`)** | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/` | Instancia os pontos flexíveis de obras civis (`ProjetoObra`, `AgrupamentoObra`, `AtividadeObra`, `FabricaCronogramaObra`, `RegraFinanceiraObra`, `GerenciadorMedicoesObra`, `RecomendacaoCanteiroObra`, `VerificadorAtrasosObra`, `ImportadorPlanilhaSinapi`, `ImportadorEapCsv`), expõe `CronogramaObraController`/`Service` (estrutura) e `ObraController`/`Service` (importação, medição e reprogramação), além de `Empresa` e adaptadores em `infra/` (`ConcordiaChronosConfig`, parsers POI/CSV, repositórios e `OpenAiReprogramacaoClient`). |
| **Aplicações DevFlow e ThesisFlow (`api/app-devflow`, `api/app-thesisflow`)** | `api/app-devflow/` e `api/app-thesisflow/` | Instâncias irmãs sobre o mesmo núcleo para sprints ágeis (`ProjetoDevFlow`, `CronogramaSoftwareController`/`Service`, `ProjetoSoftwareController`/`Service`) e TCC/pesquisa (`ProjetoThesisFlow`, `CronogramaPesquisaController`/`Service`, `ProjetoPesquisaController`/`Service`). |
| **Runtime e Banco (`api/api-runtime`, `postgres`)** | `api/api-runtime/` e `compose.yaml` | Sobe o núcleo e **uma** aplicação via `CHRONOS_APLICACAO` (`AplicacaoChronosConfig`), provê `GlobalExceptionHandler`, `SecurityConfig`, `SwaggerConfig` e migrations Flyway em `api/api-runtime/src/main/resources/db/migration/`. |

---

## 5. Modelo Estrutural de Entidades do Domínio

O diagrama abaixo reflete o modelo implementado em `api/chronos-framework/` e `api/app-concordia/` (alinhado com `api/docs/entidades.mmd`):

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

    class ProjetoObra {
        +UnidadeFederativa uf
        +ZoneId fusoHorario
    }

    class Cronograma {
        <<abstract>>
        +UUID id
        +String nome
        +String codigo
        +Double posicao
    }

    class Agrupamento {
        <<abstract>>
        +BigDecimal progressoConsolidado
    }

    class AgrupamentoObra

    class Atividade {
        <<abstract>>
        +String descricao
        +OffsetDateTime inicio
        +OffsetDateTime fim
        +Integer prazoEsperadoDias
        +obterPercentualAtual() BigDecimal
        +obterQuantidadeAtual() BigDecimal
        +estaIniciada() boolean
    }

    class AtividadeObra {
        +String codigoComposicao
        +BigDecimal quantidadeOrcada
        +BigDecimal valorTotalOrcado
    }

    class Medicao {
        +UUID id
        +BigDecimal percentualExecutado
        +BigDecimal quantidadeExecutada
        +String motivoAtraso
        +Integer diasAtraso
        +OffsetDateTime registradaEm
    }

    class Dependencia {
        +UUID id
        +TipoDependencia tipo
        +int desfasamentoDias
        +boolean obrigatoria
    }

    Projeto <|-- ProjetoObra
    Projeto "1" *-- "*" Cronograma : cronogramas
    Cronograma <|-- Agrupamento
    Cronograma <|-- Atividade
    Agrupamento <|-- AgrupamentoObra
    Agrupamento "0..1" *-- "*" Cronograma : filhos
    Atividade <|-- AtividadeObra
    Empresa "0..1" <-- "*" ProjetoObra : empresaContratada
    Atividade "1" *-- "*" Medicao : medicoes
    Projeto "1" *-- "*" Dependencia : dependencias
    Dependencia "*" --> "1" Atividade : predecessora
    Dependencia "*" --> "1" Atividade : sucessora
```

---

## 6. Conceitos Transversais (Cross-Cutting Concerns)

1. **Tratamento Padronizado de Erros (RFC 7807 Problem Details):**
   - `GlobalExceptionHandler` (`api/api-runtime/src/main/java/br/com/concordia/shared/interceptors/GlobalExceptionHandler.java`) e `ConcordiaExceptionHandler` (`api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/interceptors/ConcordiaExceptionHandler.java`) interceptam exceções de domínio e validação e produzem respostas JSON `ProblemDetail`:
     - `MethodArgumentNotValidException` → `400 Bad Request` (`title: "Erro de Validação de Dados"`, propriedade `invalidFields`).
     - `IllegalArgumentException` → `400 Bad Request` (`title: "Requisição Inválida"`).
     - `EntityNotFoundException` → `404 Not Found` (`title: "Recurso Não Encontrado"`).
     - `ConflitoException` → `409 Conflict` (`title: "Conflito"`).
     - `PlanilhaInvalidaException` → `422 Unprocessable Content` (`title: "Planilha Inválida"`, propriedade `erros`).
     - `MaxUploadSizeExceededException` → `413 Content Too Large` (`title: "Arquivo Muito Grande"`).
   - No frontend, `ensureOk` e `problemMessage` (`web/src/services/apiProblem.ts`) decodificam `ProblemDetail` em `ApiProblemError` para exibição estruturada nos componentes de UI.
2. **Segurança e CORS:**
   - `SecurityConfig` (`api/api-runtime/src/main/java/br/com/concordia/shared/configs/SecurityConfig.java`) desabilita CSRF para a API stateless e libera `permitAll()` nas rotas REST na configuração atual.
3. **Documentação Viva da API e de Componentes:**
   - Especificação OpenAPI 3.1 gerada e sincronizada em `api/openapi.yaml` (Swagger UI em `/swagger` no perfil `dev`).
   - Catálogo de componentes Atomic Design mantido no Storybook (`web/src/system-design/SystemDesignOverview.stories.tsx`) com suporte ao servidor MCP em `http://localhost:6006/mcp`.

---

## 7. Decisões Arquiteturais (ADRs)

- [ADR-001 — Separação entre Domínio e Infraestrutura com Ports & Adapters](../adr/ADR-001-separacao-dominio-infraestrutura-ports-adapters.md)
- [ADR-002 — Reprogramação Assistida por IA com Fallback Determinístico Local](../adr/ADR-002-reprogramacao-assistida-por-ia-com-fallback-local.md)
- [ADR-003 — Trilha Gamificada em Atomic Design e Cliente HTTP Tipado por OpenAPI](../adr/ADR-003-trilha-gamificada-atomic-design-cliente-openapi.md)
- [ADR-004 — Modelagem de Grafo de Dependências Construtivas (DAG) e Reordenação Fracionária](../adr/ADR-004-modelagem-grafo-dependencias-eap.md)
- [Guia de Instanciação — ChronosFramework](./guia-instanciacao-chronos.md)

---

## 8. Riscos e Dívidas Técnicas Arquiteturais

| Risco / Dívida Técnica | Impacto | Mitigação Atual / Planejada |
| --- | --- | --- |
| **Autenticação aberta (`permitAll`) em `SecurityConfig`** | Qualquer cliente com acesso de rede à porta `8080` pode modificar dados de obras e catálogos. | Restrito atualmente a ambientes locais/homologação; planejada introdução de autenticação e controle de acesso por empresa. |
| **Chamada HTTP externa para IA dentro de transação** | Em `ObraService.analisarAtraso()`, a transação permanece aberta durante a chamada de `RecomendacaoCanteiroObra` ao `OpenAiReprogramacaoClient` (timeout de até 30s). | Separar a leitura de dados da obra/etapas da chamada HTTP externa a `IIaReprogramacaoClient`. |
