# Implementação Técnica — UC-OBR-008 (Importar Obra a partir da EAP em CSV)

## 1. Pontos de Entrada e Participantes

| Camada / Papel | Caminho do Arquivo | Símbolo Principal | Responsabilidade no Fluxo |
| --- | --- | --- | --- |
| Entrada REST (Controller) | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/controllers/obra/ObraController.java` | `ObraController.preVisualizarImportacao()`, `ObraController.importar()` | Rotas únicas de importação (`/api/obras/importacoes` e `/pre-visualizacao`) para Excel e CSV; repassa o arquivo (`ArquivoImportacao`) ao serviço sem lê-lo |
| Validação do Arquivo | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/dtos/ArquivoImportacao.java` | `@NotBlank`, `@Positive`, `@NotNull` | Arquivo presente e não vazio; validado com `@Valid` no `ObraService` (`@Validated`); violação vira `400` no `GlobalExceptionHandler` |
| Aplicação / Domínio | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/ObraService.java` | `ObraService.resumir()`, `ObraService.importar()` | Pede o conteúdo ao `LeitorArquivoImportacao` e o transforma no builder com `switch` exaustivo sobre o tipo selado `ConteudoImportacao` (`EapCsv` → `EapCsvBuilder`); conduz o Director e persiste a obra |
| Strategy de Leitura | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/LeitorArquivoImportacao.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/port/IImportacaoObraParser.java` | `LeitorArquivoImportacao.ler()`, `IImportacaoObraParser.extensoes()` | Contexto do Strategy: recebe todos os parsers da porta única e usa o que aceita a extensão; sem parser, `400` "Formato de arquivo não suportado" listando as extensões registradas |
| Porta e Parser CSV | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/parsers/obra/csv/ObraCsvParser.java` | `ObraCsvParser.extensoes()` (`.csv`), `ObraCsvParser.ler()` | Implementa `IImportacaoObraParser`: lê o stream UTF-8, remove BOM, valida o cabeçalho de 5 colunas e devolve `EapCsv` |
| Builder | `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/importacao/ImportacaoObraBuilder.java`, `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/importacao/EapCsvBuilder.java` | `ImportacaoObraBuilder.validar()`, `buildCabecalhoProjeto()`, `buildArvoreCronogramas()` (`final`); `EapCsvBuilder.montarResumo()`, `montarArvore()` | Template Method dentro do Builder: a base guarda o resumo, cria a obra, confere a ordem e posiciona grupos e etapas (`adicionarGrupo`, `adicionarEtapa`); o `EapCsvBuilder` só implementa os ganchos: resumo com erros de estrutura e a árvore pela numeração |
| Planilha de Exemplo | `docs/exemplo_importacao_obra.csv` | Arquivo CSV de referência | Exemplo compatível com o cabeçalho e a hierarquia esperados |

## 2. Percurso Técnico, Transações e Eventos

1. **Entrada e Contrato:** as mesmas rotas e respostas do UC-OBR-001 (`ResumoImportacaoResponse` na pré-visualização, `201` com `ImportacaoPlanilhaResponse` na criação).
2. **Controle Transacional e Persistência:** `ObraService.resumir()` roda em memória; `ObraService.importar()` é `@Transactional`, cria a obra pelo Director e executa `obraRepository.save(obra)`.

## 3. Guardrails e Restrições Técnicas (O que NÃO fazer)

- **Formato decidido fora do controller:** o controller não conhece parser nem builder; não reintroduza rotas por formato. Um formato novo é um adaptador de `IImportacaoObraParser`, um tipo em `ConteudoImportacao` e o seu builder.
- **Erros de estrutura no relatório:** duplicidade e precedência ficam em `EapCsvBuilder.montarResumo()` (chamado pelo `validar()` da base) como `ErroImportacao`, para aparecerem na pré-visualização em vez de interromper com exceção.

## 4. Diagramas

```mermaid
sequenceDiagram
    actor Gestor as Engenheiro / Gestor
    participant API as ObraController
    participant Svc as ObraService
    participant Leitor as LeitorArquivoImportacao
    participant Parser as ObraCsvParser
    participant Bld as EapCsvBuilder
    participant Dir as ImportadorCronogramaDirector
    participant DB as PostgreSQL

    Gestor->>API: POST /api/obras/importacoes?uf=RN&descricao=... (arquivo .csv)
    API->>Svc: importar(ArquivoImportacao, DadosObraImportacao)
    Note over Svc: @Valid ArquivoImportacao (400 se vazio ou formato não suportado)
    Svc->>Leitor: ler(arquivo)
    Leitor->>Parser: ler(InputStream) (extensão .csv)
    Parser-->>Svc: EapCsv (linhas)
    Svc->>Bld: new EapCsvBuilder(linhas, dados, empresa)
    Svc->>Bld: validar()
    Svc->>Dir: construirCronograma(builder)
    alt CSV válido e descrição informada
        Dir->>Bld: buildCabecalhoProjeto() / buildArvoreCronogramas()
        Svc->>DB: INSERT obra e árvore (transacional)
        Svc-->>API: ResultadoImportacao
        API-->>Gestor: 201 Created (ImportacaoPlanilhaResponse)
    else Erros de estrutura ou sem descrição
        Bld-->>API: PlanilhaInvalidaException (erros)
        API-->>Gestor: 422 (ProblemDetail + erros)
    end
```

## 5. Rastreabilidade de Testes Automatizados

| Cenário / Regra | Tipo de Teste | Arquivo de Teste | Nome do Teste / Método |
| --- | --- | --- | --- |
| `UC-OBR-008-C01`, `RN-OBR-008-01` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/parsers/obra/csv/ObraCsvParserTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoEapCsvTest.java` | `leAgrupamentosEItensComAspasEDecimalBrasileiro`, `criaObraComAEapPelaNumeracao`, `preVisualizaSemPersistir` |
| `UC-OBR-008-C02`, `RN-OBR-008-01` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoEapCsvTest.java` | `exigeDescricaoPorqueOCsvNaoTemNomeDaObra` |
| `UC-OBR-008-C03`, `RN-OBR-008-01` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/parsers/obra/csv/ObraCsvParserTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoEapCsvTest.java` | `rejeitaCabecalhoInvalido`, `rejeitaArquivoVazio`, `rejeitaQuantidadeInvalida`, `rejeitaItemComCodigoSemQuantidade`, `rejeitaNumeroErradoDeColunas`, `relataItemSemPaiAnteriorEDuplicadoSemPersistir` |
| `UC-OBR-008-C04` | Unitário (Backend) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/dtos/ArquivoImportacaoTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/LeitorArquivoImportacaoTest.java` | `recusaArquivoVazioOuAusente`, `recusaFormatoSemParserListandoOsAceitos` |
