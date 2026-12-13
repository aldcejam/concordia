import assert from 'node:assert/strict';
import { act } from 'react';
import { BacklogItemDrawer } from '@/components/organisms/BacklogItemDrawer/BacklogItemDrawer';
import {
  itemBloqueadoFixture,
  itemConcluidoFixture,
  itemEmExecucaoFixture,
  itemSemAceiteFixture,
} from '@/system-design/devflowFixtures';
import type { ApontamentoValores } from '@/types/devflow';
import { previsaoPercentual } from '@/utils/devflow';
import { createTestRunner, fireClick, fireInput, render, setupTestDom } from './testUtils';

const dom = setupTestDom();
const { testCase, printSummary } = createTestRunner('DEVFLOW — BACKLOG ITEM DRAWER');

const submit = async (container: HTMLElement) => {
  const form = container.querySelector('form[aria-label="Apontar horas"]') as HTMLFormElement;
  await act(async () => {
    form.dispatchEvent(new dom.window.Event('submit', { bubbles: true, cancelable: true }));
  });
};

const horasInput = (container: HTMLElement) => container.querySelector('form input[type="text"]') as HTMLInputElement;

async function runTests() {
  console.log('--- Renderização e estados ---');

  await testCase('não renderiza fechado nem sem item', () => {
    const fechado = render(<BacklogItemDrawer isOpen={false} item={itemEmExecucaoFixture} onClose={() => {}} />);
    assert.equal(fechado.container.innerHTML, '');
    fechado.unmount();
    const semItem = render(<BacklogItemDrawer isOpen item={null} onClose={() => {}} />);
    assert.equal(semItem.container.innerHTML, '');
    semItem.unmount();
  });

  await testCase('mostra chave, tipo, branch, squad, story points, valor de negócio e horas', () => {
    const { container, unmount } = render(
      <BacklogItemDrawer isOpen item={itemEmExecucaoFixture} estado="in_progress" onClose={() => {}} />,
    );
    const dialog = container.querySelector('[role="dialog"]');
    assert.ok(dialog);
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('PA-102'));
    assert.ok(texto.includes('HISTÓRIA'));
    assert.ok(texto.includes('feature/PA-102-recuperar-senha'));
    assert.ok(texto.includes('Squad Alfa'));
    assert.ok(texto.includes('6h / 12h'));
    assert.ok(texto.includes('EM EXECUÇÃO'));
    assert.equal(container.querySelector('[role="progressbar"]')?.getAttribute('aria-valuenow'), '50');
    unmount();
  });

  await testCase('item bloqueado lista as chaves que o bloqueiam', () => {
    const { container, unmount } = render(
      <BacklogItemDrawer isOpen item={itemBloqueadoFixture} estado="locked" onClose={() => {}} />,
    );
    assert.ok(container.textContent?.includes('Item bloqueado por dependências'));
    assert.ok(container.textContent?.includes('PA-102'));
    assert.ok(container.textContent?.includes('BLOQUEADO'));
    unmount();
  });

  await testCase('item concluído não oferece reporte de atraso', () => {
    const { container, unmount } = render(
      <BacklogItemDrawer isOpen item={itemConcluidoFixture} estado="completed" onClose={() => {}} onReportarAtraso={() => {}} />,
    );
    assert.ok(!container.textContent?.includes('Reportar atraso'));
    assert.ok(container.textContent?.includes('CONCLUÍDO'));
    unmount();
  });

  console.log('\n--- Apontamento de horas (total acumulado) ---');

  await testCase('envia o total acumulado, observação e atraso opcional', async () => {
    const recebidos: ApontamentoValores[] = [];
    const { container, unmount } = render(
      <BacklogItemDrawer
        isOpen
        item={itemEmExecucaoFixture}
        estado="in_progress"
        onClose={() => {}}
        onApontar={(valores) => {
          recebidos.push(valores);
        }}
      />,
    );
    assert.equal(horasInput(container).value, '6', 'o campo parte do total já consumido');
    fireInput(horasInput(container), '9,5');
    const campo = (indice: number) => container.querySelectorAll('form input')[indice] as HTMLInputElement;
    fireInput(campo(1), 'Integração com o provedor');
    fireClick(campo(2));
    fireInput(campo(3), 'Provedor instável');
    fireInput(campo(4), '2');
    await submit(container);
    assert.deepEqual(recebidos, [
      { horasConsumidas: 9.5, observacao: 'Integração com o provedor', motivoAtraso: 'Provedor instável', diasAtraso: 2 },
    ]);
    assert.ok(container.textContent?.includes('Apontamento salvo'));
    unmount();
  });

  await testCase('recusa horas inválidas sem chamar a API', async () => {
    let chamadas = 0;
    const { container, unmount } = render(
      <BacklogItemDrawer isOpen item={itemEmExecucaoFixture} onClose={() => {}} onApontar={() => void chamadas++} />,
    );
    fireInput(horasInput(container), '-3');
    await submit(container);
    assert.equal(chamadas, 0);
    assert.ok(container.textContent?.includes('número maior ou igual a zero'));
    unmount();
  });

  await testCase('exibe o erro devolvido pela API quando o apontamento falha', async () => {
    const { container, unmount } = render(
      <BacklogItemDrawer
        isOpen
        item={itemEmExecucaoFixture}
        onClose={() => {}}
        onApontar={() => Promise.reject(new Error('Horas menores que o apontamento anterior.'))}
      />,
    );
    fireInput(horasInput(container), '2');
    await submit(container);
    const alerta = container.querySelector('[role="alert"]');
    assert.ok(alerta);
    assert.ok(alerta.textContent?.includes('Horas menores que o apontamento anterior.'));
    unmount();
  });

  await testCase('regra de story points: sem critérios o percentual trava em 99%', () => {
    assert.equal(previsaoPercentual(12, 10, false), 99);
    assert.equal(previsaoPercentual(12, 10, true), 100);
    assert.equal(previsaoPercentual(5, 10, false), 50);
    const { container, unmount } = render(
      <BacklogItemDrawer isOpen item={itemSemAceiteFixture} onClose={() => {}} onApontar={() => {}} />,
    );
    assert.ok(container.textContent?.includes('travado em 99%'));
    unmount();
  });

  console.log('\n--- Critérios de aceite e atraso ---');

  await testCase('alterna os critérios de aceite pelo switch', async () => {
    const chamadas: boolean[] = [];
    const { container, unmount } = render(
      <BacklogItemDrawer
        isOpen
        item={itemEmExecucaoFixture}
        onClose={() => {}}
        onAlternarCriterios={(atendidos) => {
          chamadas.push(atendidos);
        }}
      />,
    );
    const alternar = container.querySelector('[role="switch"]') as HTMLButtonElement;
    assert.equal(alternar.getAttribute('aria-checked'), 'false');
    await act(async () => {
      alternar.click();
    });
    assert.deepEqual(chamadas, [true]);
    unmount();
  });

  await testCase('switch reflete critérios já atendidos', () => {
    const { container, unmount } = render(<BacklogItemDrawer isOpen item={itemConcluidoFixture} onClose={() => {}} />);
    assert.equal(container.querySelector('[role="switch"]')?.getAttribute('aria-checked'), 'true');
    unmount();
  });

  await testCase('"Reportar atraso" entrega o item ao chamador e Escape fecha o painel', () => {
    const reportados: string[] = [];
    let fechou = 0;
    const { container, unmount } = render(
      <BacklogItemDrawer
        isOpen
        item={itemEmExecucaoFixture}
        onClose={() => void fechou++}
        onReportarAtraso={(item) => void reportados.push(item.chave)}
      />,
    );
    const botao = Array.from(container.querySelectorAll('button')).find((b) => b.textContent?.includes('Reportar atraso'));
    assert.ok(botao);
    fireClick(botao);
    assert.deepEqual(reportados, ['PA-102']);
    act(() => {
      window.dispatchEvent(new dom.window.KeyboardEvent('keydown', { key: 'Escape' }));
    });
    assert.equal(fechou, 1);
    unmount();
  });

  printSummary();
}

runTests();
