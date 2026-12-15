<p align="center">
  <img src="docs/assets/readme/banner.svg" alt="Chronos: um cronograma, três domínios" width="100%">
</p>

<p align="center">
  <a href="https://vmi3625988.tail51cab2.ts.net/landing.html"><img alt="Demonstração ao vivo" src="https://img.shields.io/badge/demonstra%C3%A7%C3%A3o-ao%20vivo-1f4a3c?style=for-the-badge&logo=googlechrome&logoColor=white"></a>
  <img alt="Java 25" src="https://img.shields.io/badge/Java-25-c2410c?style=for-the-badge&logo=openjdk&logoColor=white">
  <img alt="Spring Boot 4.1" src="https://img.shields.io/badge/Spring%20Boot-4.1-2f8a5f?style=for-the-badge&logo=springboot&logoColor=white">
  <img alt="React 18" src="https://img.shields.io/badge/React-18-2f5ea8?style=for-the-badge&logo=react&logoColor=white">
  <img alt="PostgreSQL 17" src="https://img.shields.io/badge/PostgreSQL-17-336791?style=for-the-badge&logo=postgresql&logoColor=white">
  <img alt="Docker Compose" src="https://img.shields.io/badge/Docker-Compose-0b2019?style=for-the-badge&logo=docker&logoColor=white">
</p>

<p align="center">
  <a href="#-ver-funcionando">Ver funcionando</a> ·
  <a href="#-a-ideia">A ideia</a> ·
  <a href="#-o-mapa-do-chronos">O mapa</a> ·
  <a href="#-as-três-aplicações">As aplicações</a> ·
  <a href="#-arquitetura">Arquitetura</a> ·
  <a href="#-rodando-localmente">Rodando localmente</a>
</p>

---

O **Concordia** começou como um cronograma de obras que transforma a planilha orçamentária numa **trilha**. Cada serviço vira um ponto que a equipe vê avançar, travar ou atrasar. Quando algo atrasa, o sistema cruza as dependências e sugere o que dá para adiantar.

Desse código nasceu o **Chronos**, um framework de cronogramas. A árvore, as dependências, a medição e a reprogramação ficam num núcleo fixo, e cada domínio encaixa só as suas regras. Hoje três aplicações rodam sobre o mesmo núcleo:

<table>
  <tr>
    <td align="center" width="33%"><h3>🏗️ Concordia</h3><sub>Obras civis</sub><br><br>A planilha SINAPI vira uma trilha de serviços com peso em R$.</td>
    <td align="center" width="33%"><h3>🚀 DevFlow</h3><sub>Sprints de software</sub><br><br>O backlog vira uma trilha de histórias com story points e velocity.</td>
    <td align="center" width="33%"><h3>🎓 ThesisFlow</h3><sub>TCC e pesquisa</sub><br><br>O sumário vira uma trilha de seções que só avançam com o aval do orientador.</td>
  </tr>
</table>

## 🌐 Ver funcionando

Tudo abaixo está no ar, com três projetos de exemplo em cada aplicação, cada uma com o seu banco.

<table>
  <tr>
    <td width="33%" valign="top">
      <a href="https://vmi3625988.tail51cab2.ts.net/landing.html"><img src="docs/assets/readme/landing.webp" alt="Landing page do Concordia"></a>
      <br><b><a href="https://vmi3625988.tail51cab2.ts.net/landing.html">Landing page</a></b>
      <br><sub>O Concordia explicado em uma página, com a trilha animada em desktop, tablet e celular.</sub>
    </td>
    <td width="33%" valign="top">
      <a href="https://vmi3625988.tail51cab2.ts.net/framework.html"><img src="docs/assets/readme/framework.webp" alt="Página do framework Chronos"></a>
      <br><b><a href="https://vmi3625988.tail51cab2.ts.net/framework.html">Framework Chronos</a></b>
      <br><sub>Frozen spots e hot spots, com o mapa interativo que troca de aplicação.</sub>
    </td>
    <td width="33%" valign="top">
      <a href="https://vmi3625988.tail51cab2.ts.net/arquitetura.html"><img src="docs/assets/readme/arquitetura-hotspots.webp" alt="Página de arquitetura"></a>
      <br><b><a href="https://vmi3625988.tail51cab2.ts.net/arquitetura.html">Arquitetura</a></b>
      <br><sub>Casos de uso, BCE·VCP, classes de projeto e sequências, lidos do código.</sub>
    </td>
  </tr>
  <tr>
    <td width="33%" valign="top">
      <a href="https://vmi3625988.tail51cab2.ts.net/"><img src="docs/assets/readme/concordia-trilha.webp" alt="Concordia"></a>
      <br><b><a href="https://vmi3625988.tail51cab2.ts.net/">Concordia</a></b>
      <br><sub>Trilha da obra, dependências e importação de planilha.</sub>
    </td>
    <td width="33%" valign="top">
      <a href="https://vmi3625988.tail51cab2.ts.net:8443/"><img src="docs/assets/readme/devflow-projetos.webp" alt="DevFlow"></a>
      <br><b><a href="https://vmi3625988.tail51cab2.ts.net:8443/">DevFlow</a></b>
      <br><sub>Backlogs de sprint como trilha, com horas e critérios de aceite.</sub>
    </td>
    <td width="33%" valign="top">
      <a href="https://vmi3625988.tail51cab2.ts.net:10000/"><img src="docs/assets/readme/thesisflow-projetos.webp" alt="ThesisFlow"></a>
      <br><b><a href="https://vmi3625988.tail51cab2.ts.net:10000/">ThesisFlow</a></b>
      <br><sub>Trabalhos acadêmicos com metas de páginas e validação do orientador.</sub>
    </td>
  </tr>
</table>

| Página | Endereço |
| --- | --- |
| Landing page | https://vmi3625988.tail51cab2.ts.net/landing.html |
| Framework Chronos | https://vmi3625988.tail51cab2.ts.net/framework.html |
| Arquitetura | https://vmi3625988.tail51cab2.ts.net/arquitetura.html |
| Concordia | https://vmi3625988.tail51cab2.ts.net/ |
| DevFlow | https://vmi3625988.tail51cab2.ts.net:8443/ |
| ThesisFlow | https://vmi3625988.tail51cab2.ts.net:10000/ |

## 💡 A ideia

Uma obra, uma sprint e um TCC têm o mesmo cronograma por baixo: uma árvore de itens com peso, ligados por dependências, medidos ao longo do tempo e reprogramados quando algo atrasa. Escritos separados, cada produto teria a sua própria árvore, o seu grafo e o seu fluxo de medição. Com o Chronos, essa parte é escrita uma vez.

<p align="center">
  <img src="docs/assets/readme/anim-problema.webp" alt="Animação: as partes comuns de duas aplicações viram o núcleo do framework" width="90%">
</p>

<details>
<summary><b>Frozen spots e hot spots, em uma frase cada</b></summary>
<br>

- **Frozen spot:** o fluxo que o núcleo fixa e nenhuma aplicação reescreve. Por exemplo, `GerenciadorMedicoes.registrarMedicao()` é `final`: valida, calcula, bloqueia por precedência, propaga e detecta atraso sempre nessa ordem.
- **Hot spot:** o ponto em que a aplicação encaixa a regra do seu domínio. Por exemplo, `IRegraCalculoProgresso` diz como uma medição vira percentual. Na obra é a quantidade sobre a orçada, na sprint são as horas sobre as estimadas e no TCC são as páginas validadas sobre a meta.

</details>

## 🧭 O mapa do Chronos

No centro, o que o framework resolve para todas as aplicações. Em volta, os encaixes de cada uma. Na [página do framework](https://vmi3625988.tail51cab2.ts.net/framework.html) dá para trocar de aplicação e ver o que muda:

<p align="center">
  <img src="docs/assets/readme/anim-mapa.webp" alt="Animação do mapa do Chronos trocando entre Concordia, DevFlow e ThesisFlow" width="90%">
</p>

| Hot spot | 🏗️ Concordia | 🚀 DevFlow | 🎓 ThesisFlow |
| --- | --- | --- | --- |
| **O item de trabalho**<br><sub>`IFabricaCronograma`</sub> | Serviço da planilha SINAPI, com quantidade, unidade e preço | História ou tarefa com story points, valor de negócio e critérios de aceite | Seção textual, empírica ou de formatação, com meta e peso estimado |
| **Como medir o avanço**<br><sub>`IRegraCalculoProgresso`</sub> | Quantidade executada sobre a orçada; peso pelo valor em R$ | Horas sobre as estimadas, travado em 99% sem aceite; peso pelos pontos | Páginas validadas pelo orientador sobre a meta; peso estimado |
| **O que adiantar primeiro**<br><sub>`IRegraRecomendacaoAdiantamento`</sub> | IA escolhe as etapas livres; sem IA, as de maior valor orçado | Mais valor por ponto primeiro, sem estourar a velocity | Fundamentação e SLR primeiro, nada que dependa de comitê ou cluster |
| **De onde vem o cronograma**<br><sub>`ImportadorCronograma`</sub> | Planilha orçamentária `.xlsx` ou EAP em CSV | Backlog em JSON com épicos e dependências | Sumário em Markdown ou estrutura em JSON |
| **Quando está atrasado**<br><sub>hook `detectarAtraso`</sub> | Avanço físico 10 pontos abaixo do previsto | Horas acima da estimativa sem o aceite | Ritmo de escrita 15 pontos abaixo do previsto |

## 🧩 As três aplicações

### 🏗️ Concordia: a obra como uma trilha

A planilha orçamentária vira a EAP, e cada serviço vira um ponto da trilha com o seu peso em reais. As macroetapas ficam em abas, cada etapa mostra se está concluída, liberada ou bloqueada, e o atraso pode ser analisado com IA.

<table>
  <tr>
    <td width="50%"><img src="docs/assets/readme/concordia-trilha.webp" alt="Trilha da obra"><br><sub><b>Trilha da obra</b>: macroetapas, progresso e o botão de indicar atraso.</sub></td>
    <td width="50%"><img src="docs/assets/readme/concordia-dependencias.webp" alt="Dependências da obra"><br><sub><b>Dependências</b>: vínculos FI, II e FF, com ciclos recusados.</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/readme/concordia-importar.webp" alt="Importar orçamento"><br><sub><b>Importar orçamento</b>: planilha SINAPI ou EAP em CSV, com arquivo de exemplo.</sub></td>
    <td width="50%"><img src="docs/assets/readme/landing.webp" alt="Landing do Concordia"><br><sub><b>Landing</b>: a trilha animada que apresenta o produto.</sub></td>
  </tr>
</table>

### 🚀 DevFlow: a sprint como uma trilha

O backlog em JSON vira épicos e itens. Apontar horas faz o item avançar, os critérios de aceite levam a 100% e a velocity limita o que pode ser adiantado.

<table>
  <tr>
    <td width="50%"><img src="docs/assets/readme/devflow-projetos.webp" alt="Projetos do DevFlow"><br><sub><b>Projetos</b>: três sprints de exemplo com progresso e velocity.</sub></td>
    <td width="50%"><img src="docs/assets/readme/devflow-trilha.webp" alt="Trilha da sprint"><br><sub><b>Trilha da sprint</b>: épicos consolidados e itens em execução.</sub></td>
  </tr>
  <tr>
    <td colspan="2"><img src="docs/assets/readme/devflow-dependencias.webp" alt="Dependências do backlog"><br><sub><b>Dependências do backlog</b>: matriz de vínculos com a situação de cada um.</sub></td>
  </tr>
</table>

### 🎓 ThesisFlow: o TCC como uma trilha

O sumário em Markdown vira blocos e seções com metas de páginas. O estudante aponta o que escreveu, e o progresso só conta o que o orientador validou. Quando a coleta trava no comitê de ética ou no cluster, o sistema sugere frentes teóricas para adiantar.

<p align="center">
  <img src="docs/assets/readme/anim-trilha.webp" alt="Animação: percorrendo a trilha de um TCC e abrindo uma seção" width="90%">
</p>

<table>
  <tr>
    <td width="50%"><img src="docs/assets/readme/thesisflow-trilha.webp" alt="Trilha do trabalho"><br><sub><b>Trilha do trabalho</b>: páginas validadas e seções bloqueadas.</sub></td>
    <td width="50%"><img src="docs/assets/readme/thesisflow-secao.webp" alt="Seção aberta"><br><sub><b>Seção aberta</b>: apontar avanço, meta, peso e a dependência externa.</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/readme/thesisflow-projetos.webp" alt="Trabalhos acadêmicos"><br><sub><b>Trabalhos</b>: TCC e mestrado, com orientador e páginas validadas.</sub></td>
    <td width="50%"><img src="docs/assets/readme/thesisflow-novo.webp" alt="Novo trabalho"><br><sub><b>Novo trabalho</b>: importar o sumário em Markdown ou JSON.</sub></td>
  </tr>
</table>

### 📱 No celular

As três aplicações usam o mesmo frontend, escolhido na hora do build, e foram feitas para caber no bolso do mestre de obras, do dev e do estudante.

<p align="center">
  <img src="docs/assets/readme/mobile.webp" alt="As três aplicações no celular" width="92%">
</p>

## 🏛️ Arquitetura

Um único runtime Spring sobe o núcleo e **uma** das aplicações, escolhida pela variável `CHRONOS_APLICACAO`. O frontend React segue a mesma ideia com `VITE_CHRONOS_APLICACAO`.

```mermaid
flowchart TB
    rt(["api-runtime · CHRONOS_APLICACAO escolhe a aplicação"])

    subgraph apps["Aplicações"]
        c["🏗️ app-concordia<br/>obras · SINAPI · IA"]
        d["🚀 app-devflow<br/>backlog · story points"]
        t["🎓 app-thesisflow<br/>TCC · páginas validadas"]
    end

    hub(("implementam"))

    subgraph encaixes["Hot spots · contratos do framework"]
        f["IFabricaCronograma"]
        p["IRegraCalculo<br/>Progresso"]
        r["IRegraRecomendacao<br/>Adiantamento"]
        b["ImportadorCronograma<br/>criarProjeto · montarArvore"]
    end

    subgraph nucleo["chronos-framework · frozen spots"]
        gc["GerenciadorCronograma<br/>Composite"]
        gm["GerenciadorMedicoes<br/>Template Method"]
        va["VerificadorAtrasos<br/>Template Method"]
        di["ImportadorCronograma.importar()<br/>Template Method"]
        gd["GerenciadorDependencias<br/>grafo FI · II · FF"]
    end

    rt --> c & d & t
    c & d & t --> hub
    hub --> f & p & r & b
    f -. chamado por .- gc
    p -. chamado por .- gm
    r -. chamado por .- va
    b -. chamado por .- di
    gm --> gd
    va --> gd

    classDef frozen fill:#0f8b8d,stroke:#0b5e5f,color:#fff
    classDef hot fill:#fff7ed,stroke:#c2410c,color:#7c2d12
    classDef obra fill:#c2410c,stroke:#7c2d12,color:#fff
    classDef dev fill:#2f5ea8,stroke:#1e3a6e,color:#fff
    classDef tcc fill:#93407d,stroke:#5e2650,color:#fff
    classDef run fill:#1f4a3c,stroke:#0b2019,color:#fff
    class gc,gm,va,gd,di frozen
    class f,p,r,b hot
    class c obra
    class d dev
    class t tcc
    class rt,hub run
```

A [página de arquitetura](https://vmi3625988.tail51cab2.ts.net/arquitetura.html) é gerada a partir do código. Cada caso de uso tem a análise de robustez com as classes participantes (BCE·VCP). Um clique no controle abre as classes de projeto reais, e o diagrama de sequência mostra cada hook:

<p align="center">
  <img src="docs/assets/readme/anim-arquitetura.webp" alt="Animação: navegando por um caso de uso na página de arquitetura" width="90%">
</p>

<table>
  <tr>
    <td width="50%"><img src="docs/assets/readme/arquitetura-caso.webp" alt="BCE·VCP de um caso de uso"><br><sub><b>Análise e projeto</b>: BCE·VCP do caso <i>ThesisFlow · Analisar atraso</i>.</sub></td>
    <td width="50%"><img src="docs/assets/readme/arquitetura-sequencia.webp" alt="Diagrama de sequência"><br><sub><b>Sequência</b>: os hooks <code>montarContexto</code> e <code>validarAdiantamento</code> em ação.</sub></td>
  </tr>
</table>

<details>
<summary><b>Módulos do backend</b></summary>
<br>

| Módulo | O que tem |
| --- | --- |
| [`api/chronos-framework`](api/chronos-framework) | Núcleo: entidades da árvore (`Projeto`, `Agrupamento`, `Atividade`), dependências, medição, reprogramação e importação. |
| [`api/app-concordia`](api/app-concordia) | Obras: planilha SINAPI, EAP em CSV, regra financeira, recomendação com IA e empresas. |
| [`api/app-devflow`](api/app-devflow) | Sprints: backlog em JSON, regra de story points e recomendação por valor por ponto. |
| [`api/app-thesisflow`](api/app-thesisflow) | Pesquisa: sumário em Markdown, regra de meta de páginas e recomendação de frente teórica. |
| [`api/api-runtime`](api/api-runtime) | O runtime Spring Boot que sobe o núcleo e a aplicação escolhida. |

</details>

<details>
<summary><b>Padrões de projeto usados</b></summary>
<br>

| Padrão | Onde |
| --- | --- |
| **Composite** | `Projeto` → `Agrupamento` → `Atividade`: o progresso desce e o avanço sobe pela árvore. |
| **Template Method** | `GerenciadorMedicoes`, `VerificadorAtrasosERecomendacao` e `ImportadorCronograma`: o fluxo é `final` e os hooks ficam com a aplicação. Na importação, `importar()` fixa a ordem cabeçalho → árvore → grafo de dependências (`criarProjeto`, `montarArvore` e o hook `montarDependencias`). |
| **Strategy** | `IRegraCalculoProgresso` e `IRegraRecomendacaoAdiantamento`. |
| **Abstract Factory** | `IFabricaCronograma` (`services/hot/criacao`), usada pelo `GerenciadorCronograma`. |
| **Ports & Adapters** | `IRepositorioProjeto`, `IDependenciaRepository` e o cliente de IA como portas, com os adaptadores em `infra`. |

</details>

## 🛠️ Stack

| Camada | Tecnologia |
| --- | --- |
| Backend | Java 25, Spring Boot 4.1 (WebMVC, Data JPA, Validation, Security, Actuator), Apache POI, MapStruct, SpringDoc OpenAPI |
| Frontend | React 18, TypeScript 5.7, Vite 6, Tailwind CSS 3.4, TanStack Query 5, React Router 6, Orval, Storybook 10 |
| Dados | PostgreSQL 17, com um banco por aplicação e migrações Flyway |
| IA | Cliente compatível com a API da OpenAI, com fallback local quando a IA não responde |
| Infra | Docker Compose; nginx com CSP, rate limit e cabeçalhos de segurança na frente de cada frontend |

## 🚀 Rodando localmente

**As três APIs** usam a mesma imagem, um Postgres e um banco por aplicação:

```bash
docker compose -f compose.apis.yaml up -d --build
# Concordia  → http://localhost:8080/swagger
# DevFlow    → http://localhost:8081/swagger
# ThesisFlow → http://localhost:8082/swagger
```

**O frontend** é um só, e a variável escolhe a aplicação:

```bash
cd web
npm install
VITE_CHRONOS_APLICACAO=concordia  npm run dev   # http://localhost:5173
VITE_CHRONOS_APLICACAO=devflow    npm run dev   # http://localhost:5175
VITE_CHRONOS_APLICACAO=thesisflow npm run dev   # http://localhost:5176
npm run dev:landing                              # landing e página do framework
```

**Tudo de uma vez**, como no servidor, com as 3 APIs, os 3 frontends e o banco:

```bash
echo "POSTGRES_PASSWORD=$(openssl rand -hex 24)" > .env   # e as chaves da IA, se quiser
docker compose -f compose.deploy.yaml up -d --build
```

<details>
<summary><b>Testes e verificações</b></summary>
<br>

| O quê | Onde | Comando |
| --- | --- | --- |
| Testes do backend | `api/` | `mvn test` |
| Formatação do backend | `api/` | `mvn spotless:check` |
| Testes de componentes | `web/` | `npm run test` |
| E2E e acessibilidade | `web/` | `npm run test:e2e` |
| Lint | `web/` | `npm run lint` |
| Cliente HTTP a partir do OpenAPI | `web/` | `npm run generate:api` |
| Catálogo de componentes | `web/` | `npm run storybook` |

</details>

## 📚 Documentação

| Para | Onde |
| --- | --- |
| Visão do produto, áreas e regras | [`docs/README.md`](docs/README.md) |
| Casos de uso | [`docs/use-cases`](docs/use-cases/README.md) |
| Vocabulário do domínio | [`docs/domain/ubiquitous-language.md`](docs/domain/ubiquitous-language.md) |
| Arquitetura, C4 e ADRs | [`docs/technical/architecture`](docs/technical/architecture/README.md) · [`docs/technical/adr`](docs/technical/adr/README.md) |
| Guia de instanciação do Chronos | [`docs/technical/architecture/guia-instanciacao-chronos.md`](docs/technical/architecture/guia-instanciacao-chronos.md) |
| Fonte dos diagramas | [`docs/technical/architecture/diagramas`](docs/technical/architecture/diagramas) |
| Slides do framework | [`docs/slides_framework.pdf`](docs/slides_framework.pdf) |
| Convenções para quem contribui | [`AGENTS.md`](AGENTS.md) |

<p align="center">
  <br>
  <sub>Feito sobre o Chronos: um núcleo, três domínios e a mesma trilha.</sub>
</p>
