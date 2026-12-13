import assert from 'node:assert/strict';
import { ProjetoPesquisaCard } from '@/components/molecules/ProjetoPesquisaCard/ProjetoPesquisaCard';
import { ResearchTrail } from '@/components/organisms/ResearchTrail/ResearchTrail';
import {
  blocosPesquisaFixture,
  projetoPesquisaFixture,
  secaoAbntFixture,
  secaoBloqueadaFixture,
  secaoConcluidaFixture,
  secaoEmEscritaFixture,
  secoesPesquisaFixture,
} from '@/system-design/thesisflowFixtures';
import { agruparPorBloco, estadoDaSecao, formatQuantidade } from '@/utils/thesisflow';
import { createTestRunner, fireClick, render, setupTestDom } from './testUtils';

setupTestDom();
const { testCase, printSummary } = createTestRunner('THESISFLOW — TRILHA DO TRABALHO');

const estados = (container: HTMLElement) =>
  Object.fromEntries(Array.from(container.querySelectorAll('[data-secao-id]')).map((no) => [no.getAttribute('data-secao-id'), no.getAttribute('data-estado')]));

async function runTests() {
  console.log('--- Regras de apresentação ---');

  await testCase('estado da seção: concluída, adiantável, bloqueada, em escrita e planejada', () => {
    assert.equal(estadoDaSecao(secaoConcluidaFixture), 'completed');
    assert.equal(estadoDaSecao(secaoAbntFixture, new Set(['sec-3-1'])), 'accelerate');
    assert.equal(estadoDaSecao(secaoBloqueadaFixture), 'locked');
    assert.equal(estadoDaSecao(secaoEmEscritaFixture), 'in_progress');
    assert.equal(estadoDaSecao(secaoAbntFixture), 'planned');
  });

  await testCase('agrupa por bloco na ordem dos blocos e junta as avulsas no fim', () => {
    const avulsa = { ...secaoAbntFixture, id: 'sec-x', idBloco: null };
    const grupos = agruparPorBloco(blocosPesquisaFixture, [...secoesPesquisaFixture, avulsa]);
    assert.deepEqual(grupos.map((g) => [g.id, g.secoes.length]), [['cap-1', 2], ['cap-2', 3], ['cap-3', 2], ['sem-bloco', 1]]);
  });

  await testCase('formata quantidades no singular e no plural', () => {
    assert.equal(formatQuantidade(1, 'PAGINAS'), '1 página');
    assert.equal(formatQuantidade(12.5, 'PAGINAS'), '12,5 páginas');
    assert.equal(formatQuantidade(1, 'PARECER'), '1 parecer');
    assert.equal(formatQuantidade(50, 'RESPOSTAS'), '50 respostas');
  });

  console.log('\n--- ResearchTrail ---');

  await testCase('desenha um banner por bloco, um nó por seção e o marco da defesa', () => {
    const { container, unmount } = render(<ResearchTrail blocos={blocosPesquisaFixture} secoes={secoesPesquisaFixture} />);
    const blocos = Array.from(container.querySelectorAll('section[aria-label^="Bloco"]')).map((s) => s.getAttribute('aria-label'));
    assert.deepEqual(blocos, [
      'Bloco CAP-1: Fundamentação e revisão da literatura',
      'Bloco CAP-2: Metodologia e pesquisa empírica',
      'Bloco CAP-3: Normalização e fechamento',
    ]);
    assert.equal(container.querySelectorAll('[data-secao-id]').length, 7);
    assert.equal(container.querySelectorAll('[data-marco-final]').length, 1);
    assert.ok(container.textContent?.includes('Defesa'));
    assert.ok(container.textContent?.includes('6/15 páginas validadas'));
    assert.ok(container.textContent?.includes('0/1 parecer'));
    unmount();
  });

  await testCase('sugestões da reprogramação aparecem como adiantáveis e a seleção abre a seção', () => {
    const selecionadas: string[] = [];
    const { container, unmount } = render(
      <ResearchTrail
        blocos={blocosPesquisaFixture}
        secoes={secoesPesquisaFixture}
        adiantaveisIds={new Set(['sec-3-1'])}
        onSelectSecao={(secao) => void selecionadas.push(secao.codigo)}
      />,
    );
    assert.equal(estados(container)['sec-3-1'], 'accelerate');
    assert.equal(estados(container)['sec-2-2'], 'locked');
    assert.equal(estados(container)['sec-1-1'], 'completed');
    fireClick(container.querySelector('[data-secao-id="sec-1-2"] button') as HTMLElement);
    assert.deepEqual(selecionadas, ['SEC-1.2']);
    unmount();
  });

  await testCase('estados de carregamento, erro com nova tentativa e trabalho vazio', () => {
    const carregando = render(<ResearchTrail blocos={[]} secoes={[]} isLoading />);
    assert.ok(carregando.container.querySelector('[aria-busy="true"]'));
    carregando.unmount();

    let tentativas = 0;
    const erro = render(<ResearchTrail blocos={[]} secoes={[]} errorMessage="Falhou" onRetry={() => void tentativas++} />);
    fireClick(erro.container.querySelector('[role="alert"] button') as HTMLElement);
    assert.equal(tentativas, 1);
    erro.unmount();

    const vazio = render(<ResearchTrail blocos={[]} secoes={[]} />);
    assert.ok(vazio.container.textContent?.includes('ainda não tem seções'));
    vazio.unmount();
  });

  await testCase('ProjetoPesquisaCard resume autor, orientador e páginas validadas', () => {
    const abertos: string[] = [];
    const { container, unmount } = render(<ProjetoPesquisaCard projeto={projetoPesquisaFixture} onOpen={(p) => void abertos.push(p.id)} />);
    const texto = container.textContent ?? '';
    assert.ok(texto.includes('Marina Souza') && texto.includes('Prof. Uirá Kulesza') && texto.includes('PPgSC'));
    assert.ok(texto.includes('24/51') && texto.includes('Em andamento'));
    assert.equal(container.querySelector('[role="progressbar"]')?.getAttribute('aria-valuenow'), '31.2');
    fireClick(container.querySelector('button') as HTMLElement);
    assert.deepEqual(abertos, ['tcc-1']);
    unmount();
  });

  printSummary();
}

runTests();
