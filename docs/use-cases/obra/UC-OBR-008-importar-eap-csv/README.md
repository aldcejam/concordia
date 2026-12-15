# UC-OBR-008 — Importar Obra a partir da EAP em CSV

- **Documentos do Caso:** [Regras de Negócio Locais](./business-rules.md) · [Implementação Técnica](./implementation.md)

> Desde a unificação da importação, o CSV é um **formato** da mesma importação do
> [UC-OBR-001](../UC-OBR-001-importar-planilha-orcamentaria/README.md): mesma rota, mesmo serviço, mesma tela. O
> `ObraService` identifica o formato pela extensão e escolhe o parser e o importador (`ImportadorEapCsv`). A antiga rota
> `POST /api/obras/{id}/importar`, que preenchia uma obra existente, foi removida.

## 1. Objetivo e Limites

- **Resultado entregue:** Uma **obra nova** com a EAP (agrupamentos e etapas) montada a partir de um arquivo CSV separado por ponto e vírgula (`;`).
- **Início:** O gestor envia o arquivo `.csv` em `POST /api/obras/importacoes/pre-visualizacao` (resumo) e depois em `POST /api/obras/importacoes` (criação), as mesmas rotas da planilha Excel.
- **Término:** A obra é criada com a árvore `pai → filhos` definida pela numeração da coluna `item`, e o sistema devolve o mesmo `ImportacaoPlanilhaResponse` da planilha.
- **Escopo incluído:** Cabeçalho `item;codigo;descricao;unidade;quantidade`, BOM UTF-8, campos entre aspas, decimais no padrão brasileiro, pré-visualização, unicidade de `item` e precedência Pai → Filho.
- **Fora do escopo (Limites):** Valores e pesos financeiros: o CSV não traz preços, então totais e pesos ficam zerados (aviso no resumo). Para orçamento completo, use a planilha Excel do UC-OBR-001.

## 2. Ator, Gatilho e Precondições

- **Ator / Iniciador:** Engenheiro / Gestor de Obras.
- **Gatilho:** Envio de arquivo `.csv` (`multipart/form-data`, parte `arquivo`) para as rotas de importação, com `uf`, `fusoHorario` e `descricao` (obrigatória: o CSV não tem nome da obra).
- **Precondições e Estado Inicial:** Nenhuma obra prévia é necessária.

## 3. Resultados e Garantias de Estado

- **Efeitos de sucesso:** A obra é criada (`201 Created`) com `AgrupamentoObra` nas linhas sem código e `AtividadeObra` nas linhas com código, com posições espaçadas em múltiplos de `1000.0`.
- **Garantias em caso de falha:** Arquivo inválido não cria nada: erros de formato do CSV dão `400`; erros de estrutura (item duplicado, pai ausente ou que não é grupo) e descrição ausente dão `422` com o relatório `erros`.

## UC-OBR-008-C01 — Fluxo Principal

1. O gestor envia o CSV (como `docs/exemplo_importacao_obra.csv`) na pré-visualização.
2. O `ObraService` valida o arquivo (Bean Validation em `ArquivoImportacao`: presente e não vazio), o `LeitorArquivoImportacao` escolhe o `ObraCsvParser` pela extensão `.csv` aplicando [RN-OBR-008-01](./business-rules.md#rn-obr-008-01--formato-csv-e-precedencia-hierarquica) e devolve o resumo da EAP montado pelo `ImportadorEapCsv`.
3. O gestor informa descrição e UF e confirma a importação.
4. O serviço chama `importar()` do `ImportadorEapCsv` (Template Method do `ImportadorCronograma`): cria a obra e a árvore; o serviço persiste e devolve `201`.

## 5. Cenários Alternativos e de Falha

| ID | Origem | Condição | Comportamento do Sistema | Estado Final e Garantias | Continuidade | Regras | Testes Existentes |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `UC-OBR-008-C02` | Passo 3 | A descrição da obra não foi informada (o CSV não traz nome da obra) | Recusa com `422` e erro geral pedindo a descrição | Nenhuma obra é criada | Encerra | [RN-OBR-008-01](./business-rules.md#rn-obr-008-01--formato-csv-e-precedencia-hierarquica) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoEapCsvTest.java` (`exigeDescricaoPorqueOCsvNaoTemNomeDaObra`) |
| `UC-OBR-008-C03` | Passo 2 | Cabeçalho ou número de colunas inválido, quantidade mal formatada ou item com código sem unidade/quantidade (parser, `400`); item duplicado ou filho antes do pai (resumo com `erros`; importação `422`) | Indica a linha e o motivo | Nenhuma obra é criada | Encerra | [RN-OBR-008-01](./business-rules.md#rn-obr-008-01--formato-csv-e-precedencia-hierarquica) | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/parsers/obra/csv/ObraCsvParserTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoEapCsvTest.java` (`relataItemSemPaiAnteriorEDuplicadoSemPersistir`) |
| `UC-OBR-008-C04` | Passo 2 | Arquivo ausente, vazio ou com extensão não suportada | `400`: ausente/vazio pela validação de `ArquivoImportacao` (`@Valid`); extensão sem parser pelo `LeitorArquivoImportacao` | Nada é lido nem criado | Encerra | — | `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/dtos/ArquivoImportacaoTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/LeitorArquivoImportacaoTest.java` |

## 6. Referências

- **Regras de Negócio:** [RN-OBR-008-01 — Formato CSV e Precedência Hierárquica](./business-rules.md#rn-obr-008-01--formato-csv-e-precedencia-hierarquica)
- **Contratos / APIs:** [Contrato REST Concordia API](../../../technical/api/concordia-rest-api.md)
- **Casos Relacionados:** [UC-OBR-001 — Importar Planilha Orçamentária Excel](../UC-OBR-001-importar-planilha-orcamentaria/README.md) (mesma rota e serviço)

## 7. Limitações Conhecidas

- O CSV não traz valores: `valorTotal`, pesos e BDI ficam zerados ou nulos; o resumo traz o aviso correspondente.
