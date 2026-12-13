import assert from 'node:assert/strict';
import { BacklogImportPanel } from '@/components/organisms/BacklogImportPanel/BacklogImportPanel';
import { backlogJsonFixture, backlogJsonTextoFixture } from '@/system-design/devflowFixtures';
import type { BacklogImportacao } from '@/types/devflow';
import { analisarBacklogJson } from '@/utils/devflow';
import { createTestRunner, fireClick, fireTextarea, render, setupTestDom } from './testUtils';

setupTestDom();
const { testCase, printSummary } = createTestRunner('DEVFLOW — IMPORTAÇÃO DE BACKLOG (JSON)');

const botaoImportar = (container: HTMLElement) =>
  Array.from(container.querySelectorAll('button')).find((b) => b.textContent?.includes('Importar backlog')) as HTMLButtonElement;

const comItem = (item: Record<string, unknown>) =>
  JSON.stringify({ nome: 'Sprint', velocityPontos: 10, epicos: [{ chave: 'E', nome: 'E', itens: [item] }] });

async function runTests() {
  console.log('--- analisarBacklogJson ---');

  await testCase('resume um backlog válido: épicos, itens, dependências e story points', () => {
    const resultado = analisarBacklogJson(backlogJsonTextoFixture);
    assert.ok(resultado.ok);
    assert.deepEqual(resultado.resumo, {
      nome: 'Portal de Autoatendimento — Sprint 12',
      velocityPontos: 34,
      repositorio: 'github.com/acme/portal-autoatendimento',
      epicos: 2,
      itens: 3,
      dependencias: 1,
      storyPoints: 16,
    });
  });

  await testCase('rejeita JSON malformado, vazio e que não é objeto', () => {
    const malformado = analisarBacklogJson('{ "nome": ');
    assert.ok(!malformado.ok && malformado.erro.startsWith('JSON inválido'));
    const vazio = analisarBacklogJson('   ');
    assert.ok(!vazio.ok);
    const lista = analisarBacklogJson('[]');
    assert.ok(!lista.ok && lista.erro.includes('objeto JSON'));
  });

  await testCase('valida campos obrigatórios com mensagem apontando o item', () => {
    const semNome = analisarBacklogJson(JSON.stringify({ velocityPontos: 1, epicos: [] }));
    assert.ok(!semNome.ok && semNome.erro.includes('"nome"'));
    const velocity = analisarBacklogJson(JSON.stringify({ nome: 'x', velocityPontos: 0, epicos: [] }));
    assert.ok(!velocity.ok && velocity.erro.includes('velocityPontos'));
    const semEpicos = analisarBacklogJson(JSON.stringify({ nome: 'x', velocityPontos: 5, epicos: [] }));
    assert.ok(!semEpicos.ok && semEpicos.erro.includes('ao menos um épico'));
    const semHoras = analisarBacklogJson(comItem({ chave: 'A-1', titulo: 'A', storyPoints: 1 }));
    assert.ok(!semHoras.ok && semHoras.erro.includes('A-1') && semHoras.erro.includes('horasEstimadas'));
    const tipoRuim = analisarBacklogJson(comItem({ chave: 'A-1', titulo: 'A', storyPoints: 1, horasEstimadas: 2, tipo: 'BUG' }));
    assert.ok(!tipoRuim.ok && tipoRuim.erro.includes('HISTORIA'));
  });

  await testCase('detecta chave duplicada e dependência para item inexistente', () => {
    const duplicada = analisarBacklogJson(
      JSON.stringify({
        nome: 'x',
        velocityPontos: 5,
        epicos: [{ chave: 'E', nome: 'E', itens: [
          { chave: 'A', titulo: 'A', storyPoints: 1, horasEstimadas: 1 },
          { chave: 'A', titulo: 'B', storyPoints: 1, horasEstimadas: 1 },
        ] }],
      }),
    );
    assert.ok(!duplicada.ok && duplicada.erro.includes('duplicada'));
    const orfa = analisarBacklogJson(comItem({ chave: 'A', titulo: 'A', storyPoints: 1, horasEstimadas: 1, dependeDe: ['Z'] }));
    assert.ok(!orfa.ok && orfa.erro.includes('"Z"'));
  });

  console.log('\n--- BacklogImportPanel ---');

  await testCase('começa vazio, com o botão de importar desabilitado e sem alertas', () => {
    const { container, unmount } = render(<BacklogImportPanel onImportar={() => {}} />);
    assert.ok(botaoImportar(container).disabled);
    assert.equal(container.querySelector('[role="alert"]'), null);
    assert.equal(container.querySelector('input[type="file"]')?.getAttribute('accept'), '.json');
    unmount();
  });

  await testCase('JSON inválido mostra o erro e mantém a importação bloqueada', () => {
    const { container, unmount } = render(<BacklogImportPanel onImportar={() => {}} />);
    fireTextarea(container.querySelector('textarea') as HTMLTextAreaElement, '{ "nome": ');
    const alerta = container.querySelector('[role="alert"]');
    assert.ok(alerta);
    assert.ok(alerta.textContent?.includes('JSON inválido'));
    assert.ok(botaoImportar(container).disabled);
    unmount();
  });

  await testCase('JSON válido mostra a pré-visualização e envia o backlog ao importar', () => {
    const enviados: BacklogImportacao[] = [];
    const { container, unmount } = render(<BacklogImportPanel onImportar={(backlog) => void enviados.push(backlog)} />);
    fireTextarea(container.querySelector('textarea') as HTMLTextAreaElement, backlogJsonTextoFixture);
    const previa = container.querySelector('section[aria-label="Pré-visualização do backlog"]');
    assert.ok(previa);
    const valores = Array.from(previa.querySelectorAll('dd')).map((dd) => dd.textContent);
    assert.deepEqual(valores, ['2', '3', '1', '16']);
    assert.equal(container.querySelector('[role="alert"]'), null);
    assert.ok(!botaoImportar(container).disabled);
    fireClick(botaoImportar(container));
    assert.deepEqual(enviados, [backlogJsonFixture]);
    unmount();
  });

  await testCase('mostra o erro 400 devolvido pela API e o estado de envio', () => {
    const { container, unmount } = render(
      <BacklogImportPanel onImportar={() => {}} initialText={backlogJsonTextoFixture} errorMessage="Dependência circular." isImporting />,
    );
    assert.ok(container.querySelector('[role="alert"]')?.textContent?.includes('Dependência circular.'));
    assert.equal(botaoImportar(container).getAttribute('aria-busy'), 'true');
    unmount();
  });

  printSummary();
}

runTests();
