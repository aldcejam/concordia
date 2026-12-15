# Regras de Negócio — UC-OBR-008 (Importar Obra a partir da EAP em CSV)

## RN-OBR-008-01 — Formato CSV e Precedência Hierárquica

- **Classificação:** `Invariante de Domínio`
- **Consumidores (Casos de Uso):** [UC-OBR-008](./README.md)
- **Referências:** `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/infra/parsers/obra/csv/ObraCsvParser.java` (`ObraCsvParser.ler()`, `ObraCsvParser.validarCabecalho()`, `ObraCsvParser.converter()`), `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/hot/importacao/ImportadorEapCsv.java` (`ImportadorEapCsv.montarResumo()`, `ImportadorEapCsv.montarEtapas()`), `api/app-concordia/src/main/java/br/com/concordia/apps/concordia/services/obra/ObraService.java` (`ObraService.importar()`, `ObraService.resumir()`), `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/infra/parsers/obra/csv/ObraCsvParserTest.java`, `api/app-concordia/src/test/java/br/com/concordia/apps/concordia/services/obra/ObraServiceImportacaoEapCsvTest.java`

### Enunciado
Na importação de um arquivo `.csv` (`POST /api/obras/importacoes` e `/pre-visualizacao`), o sistema exige que:
1. **Cabeçalho e Colunas Obrigatórias (parser, `400`):** A primeira linha (descontado eventual BOM UTF-8) contém exatamente `item;codigo;descricao;unidade;quantidade` (sem diferenciar maiúsculas e espaços nas bordas). Toda linha não vazia seguinte tem 5 colunas separadas por `;` (respeitando aspas), com `item` e `descricao` obrigatórios. Com `codigo`, `unidade` e `quantidade` numérica tornam-se obrigatórias.
2. **Unicidade de `item` (importador, relatório `erros`):** Nenhum código `item` se repete.
3. **Precedência Pai → Filho (importador, relatório `erros`):** Em `1.1.1`, o pai `1.1` deve ter aparecido antes e ser um grupo (linha sem `codigo`).
4. **Descrição da Obra:** O CSV não tem nome da obra; sem `descricao`, a importação é recusada (`422`).

### Exceções e Limites
- Linhas em branco após o cabeçalho são ignoradas, mas o número da linha física continua sendo reportado.
- `quantidade` aceita formatação brasileira (`"1.234,50"`) e ponto decimal (`"0.96"`).

### Exemplos Concretos
- **Válido:** `docs/exemplo_importacao_obra.csv` (`1;;SERVIÇOS PRELIMINARES;;`, `1.1;;CANTEIRO DE OBRAS;;`, `1.1.1;103689;PLACA DE OBRA...;M2;4,50`) com `descricao` informada -> cria a obra com a árvore e responde `201`.
- **Inválido:** CSV começando por `1.1;;CANTEIRO;;` na linha 2 -> o resumo traz o erro `"Item pai 1 do item 1.1 não foi encontrado antes dele."` (linha 2) e a importação responde `422`.
