import assert from 'node:assert/strict';
import { TccImportPanel, type ImportacaoTcc } from '@/components/organisms/TccImportPanel/TccImportPanel';
import { sumarioMarkdownFixture } from '@/system-design/thesisflowFixtures';
import { analisarEstruturaJson, analisarSumarioMarkdown } from '@/utils/thesisflow';
import { createTestRunner, fireClick, fireTextarea, render, setupTestDom } from './testUtils';

setupTestDom();
const { testCase, printSummary } = createTestRunner('THESISFLOW — IMPORTAÇÃO DA ESTRUTURA (MARKDOWN E JSON)');

const botao = (container: HTMLElement, texto: string) =>
  Array.from(container.querySelectorAll('button')).find((b) => b.textContent?.includes(texto)) as HTMLButtonElement;

const estruturaJson = (secoes: unknown[]) =>
  JSON.stringify({ titulo: 'TCC', orientador: 'Profa. Ana', blocos: [{ codigo: 'CAP-1', nome: 'Introdução', secoes }] });

async function runTests() {
  console.log('--- analisarSumarioMarkdown ---');

  await testCase('lê o cabeçalho, os blocos, as seções e as dependências do sumário', () => {
    const resultado = analisarSumarioMarkdown(sumarioMarkdownFixture);
    assert.ok(resultado.ok);
    assert.deepEqual(resultado.resumo, {
      titulo: 'Avaliação empírica de frameworks orientados a objetos',
      orientador: 'Prof. Uirá Kulesza',
      autor: 'Marina Souza',
      blocos: 3,
      secoes: 7,
      dependencias: 2,
      metaPaginas: 51,
    });
    const comite = resultado.estrutura.blocos[1].secoes?.[0];
    assert.equal(comite?.tipo, 'EMPIRICA');
    assert.equal(comite?.unidade, 'PARECER');
    assert.equal(comite?.comite, true);
    assert.deepEqual(resultado.estrutura.blocos[1].secoes?.[1].dependeDe, ['SEC-2.1']);
  });

  await testCase('usa o "# Título" quando não há titulo no cabeçalho', () => {
    const resultado = analisarSumarioMarkdown('---\norientador: Ana\n---\n# Meu TCC\n## [C1] Intro\n### [S1] Contexto | meta=5');
    assert.ok(resultado.ok && resultado.resumo.titulo === 'Meu TCC');
  });

  await testCase('aponta a linha do erro: meta ausente, seção fora de bloco e metadado inválido', () => {
    const semMeta = analisarSumarioMarkdown('---\ntitulo: T\norientador: O\n---\n## [C1] Intro\n### [S1] Contexto | tipo=TEXTUAL');
    assert.ok(!semMeta.ok && semMeta.erro.startsWith('Linha 6') && semMeta.erro.includes('meta='));
    const foraDeBloco = analisarSumarioMarkdown('### [S1] Solta | meta=2');
    assert.ok(!foraDeBloco.ok && foraDeBloco.erro.includes('antes de qualquer bloco'));
    const invalido = analisarSumarioMarkdown('## [C1] Intro\n### [S1] X | meta=2 | cor=azul');
    assert.ok(!invalido.ok && invalido.erro.includes('"cor=azul"'));
    const aberto = analisarSumarioMarkdown('---\ntitulo: T\n## [C1] Intro');
    assert.ok(!aberto.ok && aberto.erro.includes('não foi fechado'));
  });

  await testCase('exige orientador e recusa dependência para código inexistente', () => {
    const semOrientador = analisarSumarioMarkdown('# TCC\n## [C1] Intro\n### [S1] X | meta=2');
    assert.ok(!semOrientador.ok && semOrientador.erro.includes('orientador'));
    const fantasma = analisarSumarioMarkdown('---\ntitulo: T\norientador: O\n---\n## [C1] I\n### [S1] X | meta=2 | dependeDe=S9');
    assert.ok(!fantasma.ok && fantasma.erro.includes('"S9"'));
  });

  console.log('\n--- analisarEstruturaJson ---');

  await testCase('valida o JSON com as regras do builder da API', () => {
    assert.ok(analisarEstruturaJson(estruturaJson([{ codigo: 'S1', titulo: 'Contexto', meta: 6 }])).ok);
    const malformado = analisarEstruturaJson('{ "titulo": ');
    assert.ok(!malformado.ok && malformado.erro.startsWith('JSON inválido'));
    const metaZero = analisarEstruturaJson(estruturaJson([{ codigo: 'S1', titulo: 'X', meta: 0 }]));
    assert.ok(!metaZero.ok && metaZero.erro.includes('meta deve ser maior que zero'));
    const textualEmHoras = analisarEstruturaJson(estruturaJson([{ codigo: 'S1', titulo: 'X', meta: 4, unidade: 'HORAS' }]));
    assert.ok(!textualEmHoras.ok && textualEmHoras.erro.includes('medidas em páginas'));
    const repetido = analisarEstruturaJson(estruturaJson([{ codigo: 'CAP-1', titulo: 'X', meta: 4 }]));
    assert.ok(!repetido.ok && repetido.erro.includes('mais de uma vez'));
  });

  console.log('\n--- TccImportPanel ---');

  await testCase('Markdown válido: pré-visualiza e envia o texto cru para a API', () => {
    const enviados: ImportacaoTcc[] = [];
    const { container, unmount } = render(<TccImportPanel onImportar={(entrada) => void enviados.push(entrada)} />);
    assert.ok(botao(container, 'Importar trabalho').disabled);
    fireTextarea(container.querySelector('textarea') as HTMLTextAreaElement, sumarioMarkdownFixture);
    const previa = container.querySelector('section[aria-label="Pré-visualização da estrutura"]');
    assert.ok(previa?.textContent?.includes('Estrutura válida'));
    fireClick(botao(container, 'Importar trabalho'));
    assert.deepEqual(enviados, [{ formato: 'markdown', conteudo: sumarioMarkdownFixture }]);
    unmount();
  });

  await testCase('JSON: troca de formato limpa o editor e envia a estrutura validada', () => {
    const enviados: ImportacaoTcc[] = [];
    const { container, unmount } = render(<TccImportPanel initialText={sumarioMarkdownFixture} onImportar={(entrada) => void enviados.push(entrada)} />);
    fireClick(botao(container, 'Estrutura (JSON)'));
    assert.equal((container.querySelector('textarea') as HTMLTextAreaElement).value, '');
    assert.equal(botao(container, 'Estrutura (JSON)').getAttribute('aria-checked'), 'true');
    fireTextarea(container.querySelector('textarea') as HTMLTextAreaElement, estruturaJson([{ codigo: 'S1', titulo: 'Contexto', meta: 6 }]));
    fireClick(botao(container, 'Importar trabalho'));
    assert.equal(enviados.length, 1);
    assert.equal(enviados[0].formato, 'json');
    unmount();
  });

  await testCase('mostra o erro local e o erro devolvido pela API', () => {
    const { container, unmount } = render(
      <TccImportPanel initialText={"## [C1] Intro\n### [S1] X"} errorMessage="Markdown, linha 3: tipo inválido." onImportar={() => {}} />,
    );
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('A estrutura não pode ser importada'));
    assert.ok(texto.includes('A API recusou a estrutura') && texto.includes('Markdown, linha 3'));
    assert.ok(botao(container, 'Importar trabalho').disabled);
    unmount();
  });

  printSummary();
}

runTests();
