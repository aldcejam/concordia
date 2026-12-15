# Diagramas de arquitetura

Fonte da página "Concordia · arquitetura atual": casos de uso, robustez (BCE), classes participantes (VCP) e sequência,
organizados por frozen spots e hot spots do ChronosFramework.

| Arquivo | O que é |
|---|---|
| `diagramas.json` | Os diagramas. O `path` de cada um define a posição no menu lateral (`["Hot spots", "Importação · ImportadorCronograma", "Obra · UC-OBR-001 Importar planilha"]`); `nav` dá a descrição de cada grupo. |
| `catalogo-classes.json` | Uma entrada por classe: `desc` (para que serve, uma frase) e `faz` (principais responsabilidades). Vale para a classe em todos os diagramas. |

## Ao mudar o código

- **Classe nova num diagrama:** acrescente a entrada dela em `catalogo-classes.json`; sem ela, a classe fica sem descrição.
- **Caso de uso novo:** coloque o `path` embaixo do frozen spot que ele usa ou do hot spot que ele implementa.

## Como gerar a página

Usa a skill `arch-diagrams` do Claude Code (`~/.claude/skills/arch-diagrams`). Da raiz do repositório:

```sh
SK=~/.claude/skills/arch-diagrams/scripts
D=docs/technical/architecture/diagramas
python3 -I $SK/bcevcp_from_vcp.py $D/diagramas.json --root . -o /tmp/diagramas-bcevcp.json
python3 -I $SK/build.py /tmp/diagramas-bcevcp.json --catalogo $D/catalogo-classes.json -o /tmp/arquitetura.html
```

O primeiro passo lê os `.java` citados e monta o diagrama de classes de cada caso (BCE·VCP); o segundo gera o HTML.
