# Implementação Técnica — UC-OBR-001 (Importar Planilha Orçamentária Excel)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada UI (Página) | `web/src/pages/ImportarObraPage.tsx` | `ImportarObraPage` | Conduz o assistente de 3 passos (upload, revisão da EAP com formulário de dados da obra e tela de sucesso) |
| Componentes UI | `web/src/components/molecules/FileDropzone/FileDropzone.tsx`, `web/src/components/organisms/ImportPreviewPanel/ImportPreviewPanel.tsx`, `web/src/components/organisms/EapTree/EapTree.tsx`, `web/src/components/molecules/ImportErrorReport/ImportErrorReport.tsx` | `FileDropzone`, `ImportPreviewPanel`, `EapTree`, `ImportErrorReport` | Seleção/validação de extensão `.xlsx`/`.xls`, exibição de métricas, árvore interativa da EAP e tabela de erros por linha/coluna |
| Cliente HTTP Gerado | `web/src/api/generated/obras/obras.ts`, `web/src/services/apiProblem.ts` | `preVisualizarPlanilha()`, `importarPlanilha()`, `ensureOk()` | Envia `multipart/form-data` para a API e converte respostas HTTP 4xx/422 em `ApiProblemError` |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/controllers/obra/ObraController.java` | `ObraController.preVisualizarPlanilha()`, `ObraController.importarPlanilha()` | Recebe o `MultipartFile`, converte o fuso horário e repassa o arquivo (`ArquivoImportacao`: nome, tamanho e conteúdo) ao `ObraService` pelo fluxo de planilha; não lê o arquivo |
| Porta e Parser de Infraestrutura | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/port/IImportacaoObraParser.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/LeitorArquivoImportacao.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/parsers/obra/planilha/OrcamentoPlanilhaParser.java` | `LeitorArquivoImportacao.ler()`, `OrcamentoPlanilhaParser.extensoes()` (`.xlsx`, `.xls`), `OrcamentoPlanilhaParser.ler()` | O leitor (Strategy) escolhe o parser pela extensão; o parser abre a planilha via Apache POI (`WorkbookFactory.create`) e extrai seções, itens, cabeçalho e erros de leitura |
| Aplicação / Domínio | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/ObraService.java` | `ObraService.resumir()`, `ObraService.importar()` | Valida o arquivo (`@Valid`: presente e não vazio), lê pelo `LeitorArquivoImportacao` e transforma `PlanilhaOrcamento` em `ImportadorPlanilhaSinapi`, monta a árvore da EAP, aplica `RN-OBR-001`, `RN-OBR-001-01` e `RN-OBR-001-02`, calcula pesos e persiste a `Obra` |
| Entidades e Persistência | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/entities/hierarquia/ProjetoObra.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/entities/hierarquia/AgrupamentoObra.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/entities/hierarquia/AtividadeObra.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/repositories/obra/ObraRepositoryImpl.java` | `ProjetoObra`, `AgrupamentoObra`, `AtividadeObra`, `ObraRepositoryImpl.save()` | Persiste em cascata a obra e a árvore do cronograma (herança `JOINED`: `projeto`/`projeto_obra`, `cronograma`, `agrupamento`/`agrupamento_obra` e `atividade`/`atividade_obra`) |
| Tratamento de Exceções | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/interceptors/ConcordiaExceptionHandler.java` | `ConcordiaExceptionHandler.handlePlanilhaInvalida()` | Converte `PlanilhaInvalidaException` em `ProblemDetail` HTTP `422 Unprocessable Content` contendo a propriedade `erros` |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:**
   - Pré-visualização: `POST /api/obras/importacoes/pre-visualizacao` (`multipart/form-data` com parte `arquivo`). Responde sempre `200 OK` quando o arquivo possui extensão `.xlsx`/`.xls` e tamanho até 20 MB, mesmo que a planilha possua erros de estrutura ou conteúdo (indicados por `valida: false` e lista `erros` em `ResumoImportacaoResponse`).
   - Importação: `POST /api/obras/importacoes` (`multipart/form-data` com parte `arquivo` e query params `descricao`, `uf`, `fusoHorario` com padrão `America/Sao_Paulo` e `idEmpresa` opcional).
2. **Controle Transacional e Persistência:**
   - `ObraService.resumir()` executa exclusivamente em memória, sem abrir transação nem acessar o banco.
   - `ObraService.importar()` é anotado com `@Transactional`. Ele obtém a empresa (`CronogramaObraService.obterEmpresa()`) se `idEmpresa` for informado, escolhe o importador pela extensão, valida a árvore (`importador.validar()`) e chama `GerenciadorCronograma.importar(importador)`. O Template Method `ImportadorCronograma.importar()` cria a `ProjetoObra` (status inicial `StatusProjeto.EM_PLANEJAMENTO`) e monta a árvore de `AgrupamentoObra` e `AtividadeObra` em pré-ordem, com posições espaçadas de `1000.0` (`ImportadorObra`); o núcleo grava o projeto e, por `CascadeType.ALL` em `Projeto.cronogramas`, toda a árvore na mesma transação.
3. **Eventos e Processamento Assíncrono:**
   - O processamento ocorre de forma integralmente síncrona na requisição HTTP. No frontend, após o sucesso da mutação de importação, `ImportarObraPage` invalida a query `getListarQueryKey()` do TanStack Query para atualizar a listagem de obras.
4. **Tratamento de Falhas e Retentativas:**
   - Arquivo ausente, vazio ou com extensão diferente de `.xlsx`/`.xls`/`.csv` (Bean Validation em `ArquivoImportacao`, aplicada com `@Valid` no `ObraService` anotado com `@Validated`) ou `fusoHorario` inválido (no controller) lança `IllegalArgumentException`, traduzido por `GlobalExceptionHandler.handleIllegalArgument()` em HTTP `400 Bad Request`.
   - Upload acima de 20 MB lança `MaxUploadSizeExceededException`, traduzido em HTTP `413 Content Too Large`.
   - Planilha com `erros` de validação ou sem descrição da obra lança `PlanilhaInvalidaException`, traduzido em HTTP `422 Unprocessable Content` com a lista estruturada `erros` (`linha`, `coluna`, `mensagem`).

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Isolamento de Apache POI na Infraestrutura:** Nunca vaze tipos do Apache POI (`Workbook`, `Sheet`, `Row`, `Cell`) para o pacote `br.com.concordia.obra.domain`. `OrcamentoPlanilhaParser` deve sempre converter a planilha em `PlanilhaOrcamento` (`SecaoPlanilha`, `ItemPlanilha`, `ErroImportacao`) antes de invocar `ObraService`.
- **Acumulação de Erros de Parsing:** Em `OrcamentoPlanilhaParser` e `ImportadorPlanilhaSinapi.montarResumo()` (gancho do Template Method em `ImportadorObra`), nunca interrompa a leitura no primeiro erro de linha/célula lançando exceção imediata; acumule todos os problemas em `List<ErroImportacao>` para que o usuário receba o relatório completo de uma só vez.
- **Unicidade de `(id_projeto, codigo)` no Banco:** O índice único parcial criado na `V2__dados_orcamentarios_item_eap.sql` e levado à árvore genérica nas V4, V7 e V8 chama-se hoje `uk_cronograma_id_projeto_codigo`, sobre `cronograma (id_projeto, codigo)` quando o código não é nulo. Nunca remova a validação de `codigosUsados` em `ImportadorPlanilhaSinapi.montarResumo()` (gancho do Template Method em `ImportadorObra`), pois ela impede violação de constraint SQL durante o `save` transacional.
- **Adaptação de Erros do Cliente Orval:** No frontend, os clientes gerados pelo Orval resolvem a Promise mesmo para status HTTP 4xx/5xx. Sempre envolva as chamadas `preVisualizarPlanilha` e `importarPlanilha` com `ensureOk()` (`web/src/services/apiProblem.ts`) para que o TanStack Query capture `ApiProblemError` e exiba o `ImportErrorReport`.

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Gestor as Engenheiro / Gestor
    participant UI as ImportarObraPage (Web)
    participant API as ObraController
    participant Service as ObraService
    participant Parser as LeitorArquivoImportacao → OrcamentoPlanilhaParser
    participant DB as PostgreSQL

    Gestor->>UI: Seleciona arquivo .xlsx/.xls
    UI->>API: POST /api/obras/importacoes/pre-visualizacao (multipart)
    API->>Service: resumir(ArquivoImportacao)
    Service->>Parser: ler(InputStream)
    Parser-->>Service: PlanilhaOrcamento (secoes, itens, erros)
    Service-->>API: ResumoImportacao (EAP, totais, pesos, valida, erros, avisos)
    API-->>UI: 200 OK (ResumoImportacaoResponse)
    UI-->>Gestor: Exibe árvore EAP, métricas ou relatório de erros

    Gestor->>UI: Informa UF/descrição e clica em "Importar e gerar trilha"
    UI->>API: POST /api/obras/importacoes?uf=RN&descricao=... (multipart)
    API->>Service: importar(ArquivoImportacao, DadosObraImportacao)
    Service->>Parser: ler(InputStream)
    Parser-->>Service: PlanilhaOrcamento
    alt Planilha válida e descrição preenchida
        Service->>DB: INSERT projeto/projeto_obra, cronograma, agrupamento_obra, atividade_obra (transacional, via GerenciadorCronograma.importar)
        DB-->>Service: ProjetoObra persistida
        Service-->>API: ResultadoImportacao
        API-->>UI: 201 Created (ImportacaoPlanilhaResponse)
        UI-->>Gestor: Exibe tela de sucesso e links para trilha/dependências
    else Planilha inválida ou sem descrição
        Service-->>API: PlanilhaInvalidaException (erros)
        API-->>UI: 422 Unprocessable Content (ProblemDetail + erros)
        UI-->>Gestor: Exibe ImportErrorReport
    end
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-001-C01`, `RN-OBR-001-01` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/parsers/obra/planilha/OrcamentoPlanilhaParserTest.java` | `leAPlanilhaAnaliticaDeExemploDoRepositorio`, `leBlocoAnaliticoMinimo`, `leSinteticaComCabecalhosSinonimosEIgnoraRodape`, `converteNumerosNoPadraoBrasileiro` |
| `UC-OBR-001-C01`, `RN-OBR-001` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoPlanilhaTest.java` | `resumeArvoreCustosEPesos`, `persisteObraComMacroetapasSubetapasEItens`, `usaDescricaoInformadaPeloUsuario` |
| `UC-OBR-001-C02`, `RN-OBR-001-02` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoPlanilhaTest.java` | `cadastraItensSemBancoComoComposicaoPropria` |
| `UC-OBR-001-C03`, `RN-OBR-001-02` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoPlanilhaTest.java` | `avisaQuandoTotalInformadoDivergeDaSomaDosItens` |
| `UC-OBR-001-C05`, `RN-OBR-001-01`, `RN-OBR-001-02` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/parsers/obra/planilha/OrcamentoPlanilhaParserTest.java` | `relataQuantidadeMalFormatadaComLinhaEColuna`, `relataColunasObrigatoriasAusentes`, `rejeitaArquivoQueNaoEPlanilha`, `rejeitaPlanilhaSemCabecalhoReconhecido` |
| `UC-OBR-001-C05`, `UC-OBR-001-C06`, `RN-OBR-001-02` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoPlanilhaTest.java` | `relataCodigosDuplicados`, `naoPersistePlanilhaComErros`, `exigeDescricaoQuandoPlanilhaNaoTemNomeDaObra` |
| `UC-OBR-001-C01`, `UC-OBR-001-C04`, `UC-OBR-001-C05` | Componente (Frontend) | `web/src/tests/ImportacaoPlanilha.component.test.tsx` | `runTests` (`FileDropzone`, `ImportErrorReport`, `ImportSummaryStats`, `EapTree`, `ImportPreviewPanel`, `ensureOk`) |
| `UC-OBR-001-C01`, `UC-OBR-001-C04`, `UC-OBR-001-C05` | E2E / Acessibilidade (Playwright) | `web/tests/e2e/importacao.spec.ts` | `UC01: valida a planilha, mostra o resumo e importa a obra`, `UC01 (3a): exibe o relatório de erros quando a planilha é inválida`, `UC01: recusa arquivos que não são planilhas Excel sem chamar a API`, `UC01: mostra o relatório devolvido pela API quando a importação responde 422`, `UC01: tela de importação sem violações críticas de acessibilidade` |

Não há teste automatizado de integração HTTP para `UC-OBR-001-C07` (empresa inexistente durante a importação da planilha Excel).
