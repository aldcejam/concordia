# Concordia — instruções para agentes

Este arquivo é o índice de contexto do repositório. Antes de alterar código,
leia as instruções aplicáveis ao caminho modificado e consulte a documentação
do fluxo envolvido.

## Ordem de leitura

1. `AGENTS.md` na raiz (este arquivo).
2. Regras em `.agents/rules/` específicas para o caminho alterado (ex.: `.agents/rules/frontend.md` para `web/**`).
3. Documentação técnica indicada no Mapa do Repositório abaixo.
4. Skills em `.agents/skills/` quando a tarefa se enquadrar em uma delas.

Não altere `.agents/`, `docs/` ou arquivos de configuração apenas para
registrar estas instruções. Eles são fontes de contexto do projeto.

---

## Mapa do repositório

| Caso | Procure primeiro | Depois valide |
| --- | --- | --- |
| Visão geral, requisitos e regras de negócio | `docs/visao_geral_e_requisitos.md` | `docs/casos_de_uso.md`, `docs/fluxo_de_usuarios.md` |
| Interface gamificada (estilo Duolingo) e UX | `docs/ux_duolingo_style.md`, `.agents/skills/atomic-design/SKILL.md` | `web/src/components/`, `docs/fluxo_de_usuarios.md` |
| Telas, componentes e desenvolvimento frontend | `.agents/rules/frontend.md`, `.agents/skills/frontend-development/SKILL.md`, `web/src/` | `web/package.json`, `web/src/styles.css` |
| Design System e organização Atomic Design | `.agents/skills/atomic-design/SKILL.md` | `web/src/components/` (`atoms/`, `molecules/`, `organisms/`, `templates/`) |
| Contrato da API e cliente HTTP | `api/openapi.yaml`, `web/src/services/api.ts` | Endpoints em `api/app-concordia/`, `api/app-devflow/` e `api/app-thesisflow/`, Swagger em `http://localhost:8080/swagger` |
| Ingestão e parsing de planilhas SINAPI/EAP | `docs/use-cases/obra/UC-OBR-001-importar-planilha-orcamentaria/README.md`, `docs/orcamento_analitico.xlsx` | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/importacao/` |
| Entidades de domínio e arquitetura | `docs/technical/architecture/README.md`, `docs/technical/architecture/guia-instanciacao-chronos.md`, `api/docs/entidades.mmd` | Pacotes em `api/chronos-framework/`, `api/app-concordia/`, `api/app-devflow/` e `api/app-thesisflow/` |
| Backend Java / Spring Boot | `api/pom.xml`, `compose.yaml` | `api/chronos-framework/`, `api/app-*`, `api/api-runtime/` |
| Testes E2E, componentes e visual regression | `.agents/skills/bp-playwright/SKILL.md` | Execução de testes em `web/` |

---

## Skills disponíveis

As skills especializadas estão configuradas em `.agents/skills/`:

- **`atomic-design`** (`.agents/skills/atomic-design/SKILL.md`): Padrão de organização e composição de componentes React em hierarquia atômica (átomos, moléculas, organismos, templates e páginas), diretrizes para isolamento e componentização.
- **`frontend-development`** (`.agents/skills/frontend-development/SKILL.md`): Fluxo de desenvolvimento do frontend React/Vite do Concordia, uso de Tailwind CSS puro, Lucide React, TanStack Query, React Router e implementação da trilha gamificada/tátil.
- **`bp-playwright`** (`.agents/skills/bp-playwright/SKILL.md`): Melhores práticas para testes automatizados com Playwright (E2E, componentes, Page Object Model, fixtures, mocks, responsividade, acessibilidade e CI/CD).
- **`storybook-mcp`** (`.agents/skills/storybook-mcp/SKILL.md`): Fluxo para consultar o catálogo do Storybook via MCP antes de criar ou alterar componentes e stories.

---

## Regras essenciais

- **Frontend (`web`)**:
  - Stack: React 18+, TypeScript, Vite, Tailwind CSS puro (sem Radix/shadcn), Lucide React, React Router v6/v7 e TanStack Query com cliente HTTP manual.
  - Tipografia: Manrope e IBM Plex Mono.
  - Organize componentes segundo o padrão Atomic Design em `web/src/components/` (`atoms/`, `molecules/`, `organisms/`, `templates/`) e páginas em `web/src/pages/`.
  - Implemente o conceito visual da trilha gamificada de acompanhamento físico-financeiro da obra (estilo Duolingo tátil e blueprint grid), conforme detalhado em `docs/ux_duolingo_style.md`.
  - Trate explicitamente estados de carregamento (loading), erro (error feedback) e vazio (empty state).
- **Backend (`api`)**:
  - Java 25, Spring Boot 4+, Spring Data JPA, Spring Security, PostgreSQL.
  - Projeto Maven multi-módulo organizado em 5 módulos físicos:
    - `api/chronos-framework` (`br.com.chronos`): framework organizado em `entities/` (por agregado, com `valueobjects/`), `services/frozen/<pilar>/` (`criacao/GerenciadorCronograma<TipoProjeto, TipoAgrupamento, TipoAtividade, TipoDadosProjeto, TipoDadosAtividade>`, com fábrica, repositório e repositório de dependências obrigatórios; `dependencias/GerenciadorDependencias` + `RegraLiberacao`; `acesso/AcessoProjeto`, usado por composição pelos templates para carregar, gravar e tipar atividades sem conversão sem checagem) e `services/hot/<pilar>/` (`criacao/IFabricaCronograma`, `importacao/ImportadorCronograma`, `medicao/GerenciadorMedicoes` + `IRegraCalculoProgresso`, `reprogramacao/VerificadorAtrasosERecomendacao` + `IRegraRecomendacaoAdiantamento`, com `dtos/`), `port/` (`IRepositorioProjeto`, `IDependenciaRepository`) e `infra/` (com `exceptions/`, `configs/` e `repositories/`). Interfaces levam o prefixo `I`. Nunca depende das aplicações.
    - `api/app-concordia` (`br.com.concordia.apps.concordia`): aplicação de obras civis, no mesmo padrão do framework: `entities/`, `services/hot/<pilar>/` com as implementações dos hot spots, `services/<contexto>/` separado em `CronogramaObraService` (parte estrutural apoiada em `GerenciadorCronograma`) e `ObraService` (importação, medição e reprogramação) com seus `dtos/`, `controllers/` (`CronogramaObraController` e `ObraController`, no mesmo nível de `services/`, cada controller injetando só o próprio service), `port/` e `infra/` (`exceptions/`, `configs/`, incluindo `ConcordiaChronosConfig`, `repositories/`, `parsers/`, `clients/` e `interceptors/`).
    - `api/app-devflow` (`br.com.concordia.apps.devflow`): aplicação de sprints ágeis, no mesmo padrão: `entities/`, `services/hot/<pilar>/`, `services/projeto/` (`CronogramaSoftwareService` e `ProjetoSoftwareService`) com `dtos/`, `controllers/` (`CronogramaSoftwareController` e `ProjetoSoftwareController`), `port/` e `infra/` (incluindo `DevFlowChronosConfig`).
    - `api/app-thesisflow` (`br.com.concordia.apps.thesisflow`): aplicação de TCC e pesquisa, no mesmo padrão (`CronogramaPesquisaService`/`Controller`, `ProjetoPesquisaService`/`Controller` e `ThesisFlowChronosConfig`). O avanço das seções em páginas conta as páginas validadas pelo orientador (`RegraMetaPaginas`).
    - `api/api-runtime` (`br.com.concordia`): runtime Spring Boot, configurações compartilhadas (`shared/`) e migrations (`resources/db/migration/`).
  - O runtime sobe **uma** aplicação por vez, escolhida pela variável `CHRONOS_APLICACAO` (`concordia`, padrão, `devflow` ou `thesisflow`). Cada aplicação entra por uma configuração condicional (`ConcordiaAplicacaoConfig` / `DevFlowAplicacaoConfig` / `ThesisFlowAplicacaoConfig`) que escaneia só o próprio pacote; nada das outras é instanciado nem entra no modelo JPA. Validado por `SelecaoAplicacaoChronosTest` (Testcontainers).
  - O frontend é um só (`web/`) e segue a mesma ideia: `VITE_CHRONOS_APLICACAO` (`concordia`, padrão, `devflow` ou `thesisflow`) escolhe as rotas, o ícone, o título, o favicon, a API do proxy e a porta de desenvolvimento (5173, 5175, 5176). As identidades ficam em `web/src/aplicacoes/identidades.ts`. Ex.: `VITE_CHRONOS_APLICACAO=devflow npm run dev`.
  - Isolamento garantido por dependência Maven e validado por `ChronosFrameworkTest`, `ArquiteturaAplicacoesTest` e `ArquiteturaDtosTest`. As classes concretas da hierarquia do cronograma (subclasses de `Projeto`, `Agrupamento` e `Atividade`) existem só nas aplicações.
  - Mantenha os contratos de endpoints sincronizados em `api/openapi.yaml`.
- **Segurança**: Nunca versione chaves de acesso, credenciais, arquivos `.env` ou dumps com dados confidenciais.

---

## Validação

- **Frontend**:
  ```bash
  cd web && npm run lint && npm run build && npm run test && npm run test:e2e
  ```
- **Backend**:
  ```bash
  cd api && mvn test
  ```
- **Infraestrutura local (Banco de Dados)**:
  ```bash
  docker compose up -d postgres
  ```

## Storybook e System Design

- O catálogo canônico de componentes fica no Storybook sob a hierarquia `System Design/**`.
- Todo átomo, molécula, organismo e template reutilizável deve ter uma story adjacente ao componente, com estados relevantes e callbacks determinísticos.
- A página `System Design/Overview` documenta tokens do tema, hierarquia Atomic Design e regras de composição. Ela existe apenas no Storybook e não é uma rota de produção.
- Para iniciar o catálogo e o servidor MCP local:
  ```bash
  cd web && npm run storybook
  ```
- O MCP do projeto chama-se `concordia-storybook` e usa `http://localhost:6006/mcp`, conforme `.mcp.json`. Ao trabalhar em UI, consulte o MCP antes de assumir props, variantes ou padrões de uso.
- A skill `.agents/skills/storybook-mcp/SKILL.md` orienta a IA sobre `docs-list`, `docs-show`, `docs-show-story`, `get-storybook-story-instructions`, `stories-preview` e `test-run`.
