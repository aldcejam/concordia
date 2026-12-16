# Guia de Instanciação — ChronosFramework

Este documento atende aos três níveis de documentação de um framework orientado a objetos: **propósito e domínio** (decisão de adoção), **guia passo a passo de instanciação** (construção de uma nova aplicação sem precisar inspecionar os algoritmos internos) e **modelo de colaboração e guardrails** (manutenção e evolução do núcleo).

---

## 1. Propósito e Domínio do Framework

O **ChronosFramework** (`api/chronos-framework`, pacote `br.com.chronos`) é um framework *Gray-Box* de domínio para **planejamento, acompanhamento ponderado e reprogramação de cronogramas hierárquicos orientados por dependências**.

Ele não é executável isoladamente. Ao instanciá-lo, uma aplicação herda gratuitamente no núcleo (*Frozen Spots*):

- **Hierarquia Composite persistente** (`Projeto`, `Cronograma`, `Agrupamento`, `Atividade`, `Medicao`) com consolidação recursiva ponderada de progresso e controle de profundidade máxima;
- **Grafo Acíclico Dirigido (DAG) de precedências** (`Dependencia`, `GrafoDependencias`, `TipoDependencia` `FI`/`II`/`FF`, `RegraLiberacao`, `GerenciadorDependencias`) com detecção automática de ciclos, bloqueio de atividades e busca de candidatas independentes não iniciadas;
- **Gestão estrutural do cronograma** (`GerenciadorCronograma<TipoProjeto, TipoAgrupamento, TipoAtividade, TipoDadosProjeto, TipoDadosAtividade>`): criação, listagem, consulta e remoção de projetos, anexação de grupos e atividades na árvore JPA (devolvidos já no tipo da aplicação), importação transacional com validação de vínculos e CRUD completo de dependências. Fábrica, repositório de projetos e repositório de dependências são obrigatórios: não existe modo sem as regras de vínculo;
- **Acesso tipado ao projeto** (`AcessoProjeto<TipoProjeto, TipoAtividade>`, em `services/frozen/acesso/`): usado por composição pelos templates de medição e de reprogramação para carregar e gravar pela porta e devolver as atividades no tipo concreto da aplicação, com conversão checada;
- **Fluxos com Inversão de Controle (Template Methods `final`)**:
  - `ImportadorCronograma.importar()` — montagem ordenada de projeto, árvore e vínculos;
  - `GerenciadorMedicoes.registrarMedicao(...)` — validação de domínio, cálculo de percentual, checagem de bloqueio por predecessoras quando a medição inicia a execução (`Atividade.indicaExecucao`, critério do núcleo que a aplicação não troca), registro, propagação na árvore, persistência via `AcessoProjeto` e detecção de atraso;
  - `VerificadorAtrasosERecomendacao.analisarAtraso(...)` e `aplicarAdiantamento(...)` — identificação de candidatas livres no DAG, invocação da estratégia de recomendação, guardas estruturais contra adiantamento inválido e reordenação fracionária na trilha.

---

## 2. Como Instanciar uma Nova Aplicação (Passo a Passo)

Para criar uma nova aplicação na família (ex.: `api/app-<dominio>` em `br.com.concordia.apps.<dominio>`), implemente apenas as particularidades do novo domínio seguindo os 5 passos abaixo:

### Passo 1 — Especializar a Hierarquia Composite (`entities/hierarquia/`)

Estenda as três classes abstratas do núcleo (mapeadas com `@Entity` e `@Table` próprios em herança `JOINED`):

1. `Projeto<Dominio> extends Projeto` — atributos do cabeçalho do projeto (ex.: UF/empresa, velocity/repositório, autor/orientador);
2. `Agrupamento<Dominio> extends Agrupamento` — metadados do nó intermediário (ex.: macroetapa EAP, épico com objetivo, bloco com ementa);
3. `Atividade<Dominio> extends Atividade` — unidade folha executável e seus atributos de domínio (ex.: composição orçamentária, story points e critérios, meta de páginas/coleta).

### Passo 2 — Implementar a Porta de Persistência (`port/` e `infra/repositories/`)

1. Declare uma interface `I<Dominio>Repository extends IRepositorioProjeto<Projeto<Dominio>>` em `port/`;
2. Implemente o adaptador Spring Data JPA em `infra/repositories/`, delegando `save`, `findById`, `findAll`, `existsById` e `deleteById`. O núcleo (`GerenciadorCronograma` diretamente; `GerenciadorMedicoes` e `VerificadorAtrasosERecomendacao` pelo `AcessoProjeto`) consumirá essa porta automaticamente.

### Passo 3 — Implementar os Hot Spots dos 4 Pilares (`services/hot/`)

| Pilar | Contrato no `chronos-framework` | Técnica | O que a aplicação implementa |
| --- | --- | --- | --- |
| **1. Criação** (`services/hot/criacao/`) | `IFabricaCronograma<TipoProjeto, TipoAgrupamento, TipoAtividade, TipoDadosProjeto, TipoDadosAtividade>` | Composição (*Abstract Factory*) | Como instanciar `TipoProjeto`, `TipoAgrupamento` (o agrupamento da aplicação) e `TipoAtividade` a partir dos DTOs de entrada `TipoDadosProjeto` e `TipoDadosAtividade`. O `GerenciadorCronograma` devolve `TipoAgrupamento` e `TipoAtividade` já tipados, sem conversão no service. |
| **2. Importação** (`services/hot/importacao/`) | `ImportadorCronograma<TipoProjeto>` | Herança (*Template Method*) | `criarProjeto()`, `montarArvore(TipoProjeto)` e, opcionalmente, o hook `montarDependencias(TipoProjeto)` chamando `vincular(pred, suc)`. |
| **3. Medição** (`services/hot/medicao/`) | `IRegraCalculoProgresso<TipoAtividade>` + `GerenciadorMedicoes<TipoProjeto, TipoAtividade>` | Composição (*Strategy*) + Herança (*Template Method*) | Na Strategy: `validarMedicao`, `calcularPercentual` e `calcularPeso`. No Gerenciador: `mensagemBloqueio` e `detectarAtraso` (com o hook opcional `aoDetectarAtraso`). O tipo `TipoAtividade` declarado em `extends GerenciadorMedicoes<TipoProjeto, TipoAtividade>` é lido pelo núcleo, então a subclasse precisa fixar tipos concretos. |
| **4. Reprogramação** (`services/hot/reprogramacao/`) | `IRegraRecomendacaoAdiantamento<TipoAtividade>` + `VerificadorAtrasosERecomendacao<TipoProjeto, TipoAtividade, TipoEntradaAtraso>` | Composição (*Strategy*) + Herança (*Template Method*) | Na Strategy: `recomendar(atrasada, livres, contexto)`. No Verificador: `montarContexto(TipoProjeto, TipoEntradaAtraso)` e, opcionalmente, o hook `validarAdiantamento(atrasada, escolhida)`. Como na medição, `carregarProjeto` é `final` e a subclasse fixa tipos concretos. |

### Passo 4 — Configurar a Composição e o Isolamento de Runtime (`infra/configs/`)

1. **`<Dominio>ChronosConfig`**: classe `@Configuration` que registra os `@Bean`s das estratégias (`IRegraCalculoProgresso`, `IRegraRecomendacaoAdiantamento`), da fábrica (`IFabricaCronograma`) e dos gerenciadores tipados (`GerenciadorCronograma`, `GerenciadorMedicoes<Dominio>`, `VerificadorAtrasos<Dominio>`). O bean compartilhado `GerenciadorDependencias` já é fornecido por `ChronosFrameworkConfig`.
2. **`<Dominio>AplicacaoConfig`**: classe `@Configuration` anotada com `@ConditionalOnProperty(prefix = "chronos", name = "aplicacao", havingValue = "<id>")`, `@ComponentScan`, `@EntityScan` e `@EnableJpaRepositories` restritos ao pacote da aplicação, além de registrar `<id>` em `AplicacaoChronosConfig.APLICACOES` e na lista de módulos do `api/api-runtime/pom.xml`.

### Passo 5 — Expor Services e Controllers Separando Estrutura e Hot Spots

Mantenha dois pares coesos em `services/<contexto>/` e `controllers/<contexto>/` compartilhando o mesmo `@RequestMapping` base:

1. **`Cronograma<Dominio>Service` e `Cronograma<Dominio>Controller`**: expõem as operações estruturais apoiadas em `GerenciadorCronograma` e `GerenciadorDependencias` (CRUD de projeto, grupos, atividades e dependências) e convertem entidades em DTOs `*Output`/`*Response`;
2. **`<Dominio>Service` e `<Dominio>Controller`**: expõem no topo os fluxos dos hot spots principais (importação → medição/apontamento → análise de atraso e adiantamento) seguidos de operações complementares exclusivas do domínio, delegando leituras de retorno ao `Cronograma<Dominio>Service`.

---

## 3. Instâncias Concretas Existentes

As três aplicações do repositório demonstram como o mesmo núcleo atende domínios distintos:

| Ponto de Extensão | `app-concordia` (Obras Civis) | `app-devflow` (Sprints Ágeis) | `app-thesisflow` (Pesquisa / TCC) |
| --- | --- | --- | --- |
| **Composite (`Projeto` / `Agrupamento` / `Atividade`)** | `ProjetoObra` / `AgrupamentoObra` / `AtividadeObra` | `ProjetoDevFlow` / `AgrupamentoDevFlow` / `AtividadeDevFlow` | `ProjetoThesisFlow` / `AgrupamentoThesisFlow` / `AtividadeThesisFlow` |
| **Fábrica (`IFabricaCronograma`)** | `FabricaCronogramaObra` | `FabricaCronogramaDevFlow` | `FabricaCronogramaThesisFlow` |
| **Importador (`ImportadorCronograma`)** | `ImportadorPlanilhaSinapi` e `ImportadorEapCsv` *(usa hook default sem vínculos)* | `ImportadorBacklogJson` *(sobrescreve `montarDependencias`)* | `ImportadorEstruturaTccJson` e `ImportadorSumarioMarkdown` *(sobrescrevem `montarDependencias`)* |
| **Progresso e Peso (`IRegraCalculoProgresso`)** | `RegraFinanceiraObra` (valor orçado em R$) | `RegraStoryPoints` (horas/critérios ponderados por story points) | `RegraMetaPaginas` (páginas validadas pelo orientador / coleta ponderadas por `pesoEstimado`) |
| **Template de Medição (`GerenciadorMedicoes`)** | `GerenciadorMedicoesObra` (tolerância física de 10% na Curva S) | `GerenciadorMedicoesDevFlow` (estouro de horas estimadas + aceite de critérios) | `GerenciadorMedicoesThesisFlow` (tolerância de ritmo de 15% + validação do orientador) |
| **Recomendação (`IRegraRecomendacaoAdiantamento`)** | `RecomendacaoCanteiroObra` (IA com fallback determinístico por valor orçado) | `RecomendacaoSprintAgil` (densidade `valorNegocio / storyPoints` dentro da velocity) | `RecomendacaoFrenteTeorica` (prioriza fundamentação/SLR e formatação ABNT sem comitê/cluster) |
| **Template de Reprogramação (`VerificadorAtrasosERecomendacao`)** | `VerificadorAtrasosObra` *(usa hook `validarAdiantamento` default do núcleo)* | `VerificadorAtrasosDevFlow` *(valida critérios pendentes e limite de velocity)* | `VerificadorAtrasosThesisFlow` *(exige seção teórica independente)* |

---

## 4. Modelo de Colaboração e Inversão de Controle

O diagrama abaixo ilustra o Princípio de Hollywood (*"Don't call us, we call you"*) durante o registro de medição/apontamento: o serviço da aplicação apenas dispara o método `final` do template, e o `ChronosFramework` coordena todo o fluxo invocando os contratos implementados pela aplicação:

```mermaid
sequenceDiagram
    participant App as "<Dominio>Service"
    participant Tpl as "GerenciadorMedicoes (Frozen Template)"
    participant Acesso as "AcessoProjeto<TipoProjeto, TipoAtividade> (Frozen)"
    participant Repo as "IRepositorioProjeto<TipoProjeto> (Port)"
    participant Regra as "IRegraCalculoProgresso<TipoAtividade> (Hot Spot)"
    participant Deps as "GerenciadorDependencias (Frozen)"
    participant Ativ as "Atividade / Agrupamento (Composite)"

    App->>Tpl: registrarMedicao(projetoId, atividadeId, input)
    Tpl->>Acesso: carregar(projetoId) e buscarAtividade(projeto, atividadeId)
    Acesso->>Repo: findById(projetoId)
    Acesso-->>Tpl: atividade no tipo A (conversão checada)
    Tpl->>Regra: validarMedicao(atividade, input)
    Tpl->>Regra: calcularPercentual(atividade, input)
    Regra-->>Tpl: percentual
    alt Atividade.indicaExecucao(percentual, quantidade) [Frozen]
        Tpl->>Deps: validarPrecedencias(atividade)
        Deps-->>Tpl: predecessorasPendentes
        opt pendentes não vazias
            Tpl->>Tpl: mensagemBloqueio(atividade, pendentes) [Hot Spot]
            Tpl-->>App: throw ConflitoException
        end
    end
    Tpl->>Ativ: registrarMedicao(...)
    Tpl->>Ativ: propagarAvanco(regraProgresso)
    Ativ->>Regra: calcularPeso / calcularProgresso
    Tpl->>Acesso: salvar(projeto)
    Acesso->>Repo: save(projeto)
    Tpl->>Tpl: detectarAtraso(atividade, agora) [Hot Spot]
    opt atrasada
        Tpl->>Tpl: aoDetectarAtraso(atividade, medicao) [Hook]
    end
    Tpl-->>App: ComprovanteMedicao
```

---

## 5. Guardrails Automatizados do Framework

Toda nova aplicação ou manutenção no núcleo é verificada automaticamente na suíte `cd api && mvn test`:

- `api/chronos-framework/src/test/java/br/com/chronos/ChronosFrameworkTest.java`: garante que `br.com.chronos` não importa nenhuma classe de `br.com.concordia.apps.*`, que toda classe da hierarquia Composite no núcleo permanece `abstract` e que os invariantes de início de execução e reprogramação valem para qualquer instância;
- `api/chronos-framework/src/test/java/br/com/chronos/services/hot/medicao/GerenciadorMedicoesTest.java` e `.../services/hot/reprogramacao/VerificadorAtrasosERecomendacaoTest.java`: testam os dois Template Methods sozinhos, com hot spots falsos (bloqueio por precedência com a mensagem da aplicação, medição sem execução que não consulta precedências, parecer do núcleo sem candidatas, veto de `validarAdiantamento` sem gravar);
- `api/chronos-framework/src/test/java/br/com/chronos/services/frozen/acesso/AcessoProjetoTest.java`: garante que o tipo de atividade é lido da subclasse do template e que uma atividade de outro tipo falha cedo;
- `api/chronos-framework/src/test/java/br/com/chronos/services/frozen/criacao/GerenciadorCronogramaDependenciasTest.java`: regras de vínculo do núcleo, colaboradores obrigatórios e `criarGrupo` devolvendo o agrupamento tipado;
- `api/api-runtime/src/test/java/br/com/concordia/ArquiteturaAplicacoesTest.java`: garante isolamento mútuo entre as aplicações (`app-concordia`, `app-devflow`, `app-thesisflow`) e o pacote `shared`;
- `api/api-runtime/src/test/java/br/com/concordia/ArquiteturaDtosTest.java`: garante que DTOs HTTP (`*Request`/`*Response`) permanecem na fronteira `controllers/` e DTOs de aplicação (`*Input`/`*Output`) em pastas `dtos/`;
- `api/api-runtime/src/test/java/br/com/concordia/SelecaoAplicacaoChronosTest.java`: sobe o runtime real com PostgreSQL (Testcontainers) para cada valor de `CHRONOS_APLICACAO` e comprova que apenas os beans e entidades JPA da aplicação selecionada são carregados.
