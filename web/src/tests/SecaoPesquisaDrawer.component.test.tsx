import assert from 'node:assert/strict';
import { act } from 'react';
import { SecaoPesquisaDrawer } from '@/components/organisms/SecaoPesquisaDrawer/SecaoPesquisaDrawer';
import {
  secaoBenchmarkFixture,
  secaoBloqueadaFixture,
  secaoComiteFixture,
  secaoConcluidaFixture,
  secaoEmEscritaFixture,
} from '@/system-design/thesisflowFixtures';
import type { ApontamentoPesquisaValores, ValidacaoOrientadorValores } from '@/types/thesisflow';
import { previsaoPercentualSecao } from '@/utils/thesisflow';
import { createTestRunner, fireClick, fireInput, render, setupTestDom } from './testUtils';

const dom = setupTestDom();
const { testCase, printSummary } = createTestRunner('THESISFLOW — DRAWER DA SEÇÃO');

const formulario = (container: HTMLElement, rotulo: string) => container.querySelector(`form[aria-label="${rotulo}"]`) as HTMLFormElement;
const campos = (form: HTMLFormElement) => Array.from(form.querySelectorAll('input')) as HTMLInputElement[];
const enviar = async (form: HTMLFormElement) => {
  await act(async () => {
    form.dispatchEvent(new dom.window.Event('submit', { bubbles: true, cancelable: true }));
  });
};
const barras = (container: HTMLElement) =>
  Array.from(container.querySelectorAll('[role="progressbar"]')).map((barra) => [barra.getAttribute('aria-label'), barra.getAttribute('aria-valuenow')]);

async function runTests() {
  console.log('--- Renderização ---');

  await testCase('não renderiza fechado nem sem seção', () => {
    const fechado = render(<SecaoPesquisaDrawer isOpen={false} secao={secaoEmEscritaFixture} onClose={() => {}} />);
    assert.equal(fechado.container.innerHTML, '');
    fechado.unmount();
    const semSecao = render(<SecaoPesquisaDrawer isOpen secao={null} onClose={() => {}} />);
    assert.equal(semSecao.container.innerHTML, '');
    semSecao.unmount();
  });

  await testCase('seção textual mostra escritas × validadas sobre a meta e a validação do orientador', () => {
    const { container, unmount } = render(<SecaoPesquisaDrawer isOpen secao={secaoEmEscritaFixture} estado="in_progress" onClose={() => {}} />);
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('SEC-1.2') && texto.includes('Textual') && texto.includes('Revisão sistemática'));
    assert.ok(texto.includes('EM ESCRITA') && texto.includes('40%'));
    assert.deepEqual(barras(container), [
      ['Páginas escritas: 12 de 15 páginas', '80'],
      ['Páginas validadas: 6 de 15 páginas', '40'],
    ]);
    assert.ok(formulario(container, 'Validação do orientador'), 'seções em páginas têm validação');
    unmount();
  });

  await testCase('seção empírica mede unidades e não tem validação do orientador', () => {
    const { container, unmount } = render(<SecaoPesquisaDrawer isOpen secao={secaoBenchmarkFixture} estado="in_progress" onClose={() => {}} />);
    assert.deepEqual(barras(container), [['Concluído: 3 de 10 execuções', '30']]);
    assert.equal(formulario(container, 'Validação do orientador'), null);
    assert.ok(container.textContent?.includes('Total concluído (execuções)'));
    assert.ok(container.textContent?.includes('Janela no cluster'));
    unmount();
  });

  await testCase('seção do comitê e seção bloqueada avisam o que as segura', () => {
    const comite = render(<SecaoPesquisaDrawer isOpen secao={secaoComiteFixture} onClose={() => {}} />);
    assert.ok(comite.container.textContent?.includes('comitê de ética'));
    comite.unmount();
    const bloqueada = render(<SecaoPesquisaDrawer isOpen secao={secaoBloqueadaFixture} estado="locked" onClose={() => {}} />);
    assert.ok(bloqueada.container.textContent?.includes('Seção bloqueada por dependências'));
    assert.ok(bloqueada.container.textContent?.includes('SEC-2.1'));
    bloqueada.unmount();
  });

  await testCase('seção concluída não oferece reporte de atraso', () => {
    const { container, unmount } = render(
      <SecaoPesquisaDrawer isOpen secao={secaoConcluidaFixture} estado="completed" onClose={() => {}} onReportarAtraso={() => {}} />,
    );
    assert.ok(!container.textContent?.includes('Reportar atraso'));
    unmount();
  });

  console.log('\n--- Apontamento do autor ---');

  await testCase('envia o total de páginas escritas com observação e atraso', async () => {
    const recebidos: ApontamentoPesquisaValores[] = [];
    const { container, unmount } = render(
      <SecaoPesquisaDrawer isOpen secao={secaoEmEscritaFixture} onClose={() => {}} onApontar={(valores) => void recebidos.push(valores)} />,
    );
    const form = formulario(container, 'Apontar avanço');
    assert.equal(campos(form)[0].value, '12', 'o campo parte do total já escrito');
    fireInput(campos(form)[0], '14,5');
    fireInput(campos(form)[1], 'Seção de critérios de inclusão');
    fireClick(campos(form)[2]);
    fireInput(campos(form)[3], 'Base da ACM fora do ar');
    fireInput(campos(form)[4], '3');
    await enviar(form);
    assert.deepEqual(recebidos, [
      { quantidadeExecutada: 14.5, observacao: 'Seção de critérios de inclusão', motivoAtraso: 'Base da ACM fora do ar', diasAtraso: 3 },
    ]);
    assert.ok(container.textContent?.includes('Apontamento salvo: 14,5 páginas no total.'));
    unmount();
  });

  await testCase('não deixa as páginas escritas ficarem abaixo das já validadas', async () => {
    let chamadas = 0;
    const { container, unmount } = render(<SecaoPesquisaDrawer isOpen secao={secaoEmEscritaFixture} onClose={() => {}} onApontar={() => void chamadas++} />);
    const form = formulario(container, 'Apontar avanço');
    fireInput(campos(form)[0], '5');
    await enviar(form);
    assert.equal(chamadas, 0);
    assert.ok(container.textContent?.includes('já validou 6 páginas'));
    unmount();
  });

  await testCase('exibe o erro devolvido pela API (ex.: seção bloqueada)', async () => {
    const { container, unmount } = render(
      <SecaoPesquisaDrawer
        isOpen
        secao={secaoBloqueadaFixture}
        onClose={() => {}}
        onApontar={() => Promise.reject(new Error('Seção bloqueada: aguarda SEC-2.1.'))}
      />,
    );
    const form = formulario(container, 'Apontar avanço');
    fireInput(campos(form)[0], '10');
    await enviar(form);
    assert.ok(container.querySelector('[role="alert"]')?.textContent?.includes('Seção bloqueada: aguarda SEC-2.1.'));
    unmount();
  });

  console.log('\n--- Validação do orientador ---');

  await testCase('registra o total validado e mostra o percentual previsto', async () => {
    const recebidos: ValidacaoOrientadorValores[] = [];
    const { container, unmount } = render(
      <SecaoPesquisaDrawer isOpen secao={secaoEmEscritaFixture} onClose={() => {}} onValidar={(valores) => void recebidos.push(valores)} />,
    );
    const form = formulario(container, 'Validação do orientador');
    assert.equal(campos(form)[0].value, '6');
    fireInput(campos(form)[0], '9');
    assert.ok(form.textContent?.includes('Percentual previsto: 60%'));
    fireInput(campos(form)[1], 'Ok, ajustar a tabela 2');
    await enviar(form);
    assert.deepEqual(recebidos, [{ paginasValidadas: 9, observacao: 'Ok, ajustar a tabela 2' }]);
    assert.ok(container.textContent?.includes('Validação registrada: 9 de 12 páginas.'));
    unmount();
  });

  await testCase('o orientador não valida mais páginas do que as escritas', async () => {
    let chamadas = 0;
    const { container, unmount } = render(<SecaoPesquisaDrawer isOpen secao={secaoEmEscritaFixture} onClose={() => {}} onValidar={() => void chamadas++} />);
    const form = formulario(container, 'Validação do orientador');
    fireInput(campos(form)[0], '13');
    await enviar(form);
    assert.equal(chamadas, 0);
    assert.ok(container.textContent?.includes('Só 12 páginas foram escritas'));
    unmount();
  });

  await testCase('RegraMetaPaginas: páginas contam validadas; empíricas contam unidades; teto de 100%', () => {
    assert.equal(previsaoPercentualSecao(secaoEmEscritaFixture, 15, 6), 40);
    assert.equal(previsaoPercentualSecao(secaoEmEscritaFixture, 15, 15), 100);
    assert.equal(previsaoPercentualSecao(secaoBenchmarkFixture, 5), 50);
    assert.equal(previsaoPercentualSecao(secaoBenchmarkFixture, 12), 100);
  });

  await testCase('Escape fecha o painel e o reporte de atraso devolve a seção', () => {
    let fechou = 0;
    const reportadas: string[] = [];
    const { container, unmount } = render(
      <SecaoPesquisaDrawer isOpen secao={secaoComiteFixture} onClose={() => void fechou++} onReportarAtraso={(secao) => void reportadas.push(secao.codigo)} />,
    );
    const botao = Array.from(container.querySelectorAll('button')).find((b) => b.textContent?.includes('Reportar atraso')) as HTMLButtonElement;
    fireClick(botao);
    assert.deepEqual(reportadas, ['SEC-2.1']);
    act(() => {
      dom.window.dispatchEvent(new dom.window.KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    });
    assert.equal(fechou, 1);
    unmount();
  });

  printSummary();
}

runTests();
