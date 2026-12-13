import assert from 'node:assert/strict';
import { BacklogItemNode } from '@/components/molecules/BacklogItemNode/BacklogItemNode';
import { ProjetoSoftwareCard } from '@/components/molecules/ProjetoSoftwareCard/ProjetoSoftwareCard';
import { SprintTrail } from '@/components/organisms/SprintTrail/SprintTrail';
import { epicosFixture, itemEmExecucaoFixture, itensFixture, projetoFixture } from '@/system-design/devflowFixtures';
import { agruparPorEpico, estadoDoItem } from '@/utils/devflow';
import { createTestRunner, fireClick, render, setupTestDom } from './testUtils';

setupTestDom();
const { testCase, printSummary } = createTestRunner('DEVFLOW — SPRINT TRAIL');

const estados = (container: HTMLElement) =>
  Object.fromEntries(
    Array.from(container.querySelectorAll('[data-item-id]')).map((no) => [
      no.getAttribute('data-item-id'),
      no.getAttribute('data-estado'),
    ]),
  );

async function runTests() {
  console.log('--- Mapeamento de estados ---');

  await testCase('estadoDoItem: concluído, em execução, bloqueado, planejado e adiantável', () => {
    const [concluido, emExecucao, bloqueado, planejado] = itensFixture;
    assert.equal(estadoDoItem(concluido), 'completed');
    assert.equal(estadoDoItem(emExecucao), 'in_progress');
    assert.equal(estadoDoItem(bloqueado), 'locked');
    assert.equal(estadoDoItem(planejado), 'planned');
    assert.equal(estadoDoItem(planejado, new Set([planejado.id])), 'accelerate');
    assert.equal(estadoDoItem(concluido, new Set([concluido.id])), 'completed', 'concluído tem prioridade');
  });

  await testCase('agruparPorEpico separa os itens sem épico em uma seção final', () => {
    const secoes = agruparPorEpico(epicosFixture, itensFixture);
    assert.deepEqual(secoes.map((secao) => secao.id), ['ep-auth', 'ep-pag', 'sem-epico']);
    assert.equal(secoes[0].itens.length, 3);
    assert.equal(secoes[2].epico, null);
  });

  console.log('\n--- SprintTrail ---');

  await testCase('renderiza um nó por item com o estado correto e seções por épico', () => {
    const { container, unmount } = render(
      <SprintTrail epicos={epicosFixture} itens={itensFixture} adiantaveisIds={new Set(['it-4'])} />,
    );
    assert.deepEqual(estados(container), {
      'it-1': 'completed',
      'it-2': 'in_progress',
      'it-3': 'locked',
      'it-4': 'accelerate',
      'it-6': 'in_progress',
      'it-5': 'planned',
    });
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('Autenticação e acesso'));
    assert.ok(texto.includes('Pagamentos'));
    assert.ok(texto.includes('Sem épico'));
    assert.ok(texto.includes('62,5%'), 'progresso consolidado do épico');
    assert.ok(container.querySelector('.lucide-check'));
    assert.ok(container.querySelector('.lucide-lock-keyhole'));
    assert.ok(container.querySelector('.lucide-gem'));
    unmount();
  });

  await testCase('desenha o marco final (troféu) no fim da trilha', () => {
    const { container, unmount } = render(<SprintTrail epicos={epicosFixture} itens={itensFixture} />);
    const marco = container.querySelector('[data-marco-final]');
    assert.ok(marco);
    assert.ok(marco.querySelector('.lucide-trophy'));
    assert.ok(marco.textContent?.includes('Fim do sprint'));
    unmount();
  });

  await testCase('clicar em um nó chama onSelectItem com o item', () => {
    const escolhidos: string[] = [];
    const { container, unmount } = render(
      <SprintTrail epicos={epicosFixture} itens={itensFixture} onSelectItem={(item) => void escolhidos.push(item.chave)} />,
    );
    fireClick(container.querySelector('[data-item-id="it-2"] button') as HTMLElement);
    assert.deepEqual(escolhidos, ['PA-102']);
    unmount();
  });

  await testCase('estado vazio quando o projeto não tem itens', () => {
    const { container, unmount } = render(<SprintTrail epicos={[]} itens={[]} />);
    assert.ok(container.textContent?.includes('ainda não tem itens no backlog'));
    assert.equal(container.querySelectorAll('[data-item-id]').length, 0);
    unmount();
  });

  await testCase('estados de carregamento e de erro (com nova tentativa)', () => {
    const carregando = render(<SprintTrail epicos={[]} itens={[]} isLoading />);
    assert.equal(carregando.container.querySelector('[aria-busy="true"]')?.getAttribute('aria-label'), 'Carregando trilha do sprint');
    carregando.unmount();

    let tentativas = 0;
    const erro = render(<SprintTrail epicos={[]} itens={[]} errorMessage="Falha de rede" onRetry={() => void tentativas++} />);
    assert.ok(erro.container.querySelector('[role="alert"]')?.textContent?.includes('Falha de rede'));
    fireClick(Array.from(erro.container.querySelectorAll('button')).find((b) => b.textContent?.includes('Tentar novamente')) as HTMLElement);
    assert.equal(tentativas, 1);
    erro.unmount();
  });

  console.log('\n--- Nó e card ---');

  await testCase('BacklogItemNode mostra chave, SP, horas e anel de progresso em execução', () => {
    const { container, unmount } = render(<BacklogItemNode item={itemEmExecucaoFixture} estado="in_progress" />);
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('PA-102') && texto.includes('3 SP') && texto.includes('6h/12h'));
    const circulos = container.querySelectorAll('svg.pointer-events-none circle');
    assert.equal(circulos[1].getAttribute('stroke-dasharray'), '50 100');
    unmount();
  });

  await testCase('ProjetoSoftwareCard resume o projeto e abre ao clicar', () => {
    const abertos: string[] = [];
    const { container, unmount } = render(<ProjetoSoftwareCard projeto={projetoFixture} onOpen={(p) => void abertos.push(p.id)} />);
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('github.com/acme/portal-autoatendimento'));
    assert.ok(texto.includes('Em andamento') && texto.includes('34 SP') && texto.includes('29 SP'));
    assert.equal(container.querySelector('[role="progressbar"]')?.getAttribute('aria-valuenow'), '38.5');
    fireClick(container.querySelector('button') as HTMLElement);
    assert.deepEqual(abertos, ['proj-1']);
    unmount();
  });

  printSummary();
}

runTests();
