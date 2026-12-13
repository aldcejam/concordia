import assert from 'node:assert/strict';
import { act } from 'react';
import { BacklogImportPanel } from '@/components/organisms/BacklogImportPanel/BacklogImportPanel';
import { ExemploArquivoModal, VerExemploArquivo } from '@/components/organisms/ExemploArquivoModal/ExemploArquivoModal';
import { TccImportPanel } from '@/components/organisms/TccImportPanel/TccImportPanel';
import {
  EXEMPLO_BACKLOG_JSON,
  EXEMPLO_EAP_CSV,
  EXEMPLO_ESTRUTURA_JSON,
  EXEMPLO_PLANILHA_SINTETICA,
  EXEMPLO_SUMARIO_MARKDOWN,
  type ExemploArquivo,
} from '@/exemplos/exemplosImportacao';
import { analisarBacklogJson } from '@/utils/devflow';
import { analisarEstruturaJson, analisarSumarioMarkdown } from '@/utils/thesisflow';
import { createTestRunner, fireClick, fireKeyDown, render, setupTestDom } from './testUtils';

setupTestDom();
const { testCase, printSummary } = createTestRunner('EXEMPLOS DOS ARQUIVOS DE IMPORTAÇÃO (MODAL)');

const botao = (raiz: ParentNode, texto: string) =>
  Array.from(raiz.querySelectorAll('button')).find((b) => b.textContent?.includes(texto)) as HTMLButtonElement;
const dialogo = () => document.querySelector('[role="dialog"]') as HTMLElement | null;
const texto = (exemplo: ExemploArquivo) => (exemplo.conteudo.tipo === 'texto' ? exemplo.conteudo.texto : '');

async function runTests() {
  console.log('--- Conteúdo dos exemplos ---');

  await testCase('os exemplos de texto passam nos mesmos validadores da importação', () => {
    const backlog = analisarBacklogJson(texto(EXEMPLO_BACKLOG_JSON));
    assert.ok(backlog.ok && backlog.resumo.itens === 4 && backlog.resumo.dependencias === 3);
    const sumario = analisarSumarioMarkdown(texto(EXEMPLO_SUMARIO_MARKDOWN));
    assert.ok(sumario.ok && sumario.resumo.blocos === 3 && sumario.resumo.secoes === 8);
    const estrutura = analisarEstruturaJson(texto(EXEMPLO_ESTRUTURA_JSON));
    assert.ok(estrutura.ok && estrutura.resumo.secoes === 6);
  });

  await testCase('o CSV começa pelo cabeçalho exigido e toda linha tem as cinco colunas', () => {
    const [cabecalho, ...linhas] = texto(EXEMPLO_EAP_CSV).trim().split('\n');
    assert.equal(cabecalho, 'item;codigo;descricao;unidade;quantidade');
    assert.ok(linhas.every((linha) => linha.split(';').length === 5));
  });

  console.log('\n--- ExemploArquivoModal ---');

  await testCase('abre pelo botão, mostra a planilha e os campos obrigatórios, e fecha com Esc', () => {
    const { container, unmount } = render(<VerExemploArquivo exemplos={[EXEMPLO_PLANILHA_SINTETICA, EXEMPLO_EAP_CSV]} />);
    assert.equal(dialogo(), null);
    fireClick(botao(container, 'Ver exemplo do arquivo'));
    const modal = dialogo();
    assert.ok(modal);
    assert.equal(modal.getAttribute('aria-modal'), 'true');
    assert.ok(modal.textContent?.includes('Planilha sintética (.xlsx)'));
    assert.ok(modal.querySelector('table')?.textContent?.includes('Tapume com telha metálica'));
    assert.ok(modal.textContent?.includes('Residencial Exemplo — Bloco A'));
    assert.ok(modal.querySelectorAll('dl dt span').length >= 4, 'marca os campos obrigatórios');
    assert.equal(document.activeElement?.getAttribute('aria-label'), 'Fechar exemplo');
    fireKeyDown(document, 'Escape');
    assert.equal(dialogo(), null);
    assert.equal(document.activeElement, botao(container, 'Ver exemplo do arquivo'));
    unmount();
  });

  await testCase('troca de formato pelas abas: o CSV aparece como texto, com Copiar', () => {
    const { unmount } = render(<ExemploArquivoModal exemplos={[EXEMPLO_PLANILHA_SINTETICA, EXEMPLO_EAP_CSV]} onFechar={() => {}} />);
    const abas = Array.from(document.querySelectorAll('[role="tab"]'));
    assert.equal(abas.length, 2);
    assert.equal(abas[0].getAttribute('aria-selected'), 'true');
    assert.equal(botao(document, 'Copiar'), undefined, 'a planilha não tem Copiar');
    fireClick(abas[1]);
    assert.equal(abas[1].getAttribute('aria-selected'), 'true');
    assert.ok(dialogo()?.querySelector('pre')?.textContent?.includes('item;codigo;descricao;unidade;quantidade'));
    assert.ok(botao(document, 'Copiar'));
    assert.ok(botao(document, 'Baixar .csv'));
    unmount();
  });

  await testCase('baixa o arquivo estático da planilha e gera o arquivo dos exemplos de texto', () => {
    const cliques: { href: string; download: string }[] = [];
    const clickOriginal = window.HTMLAnchorElement.prototype.click;
    const criarOriginal = URL.createObjectURL;
    const revogarOriginal = URL.revokeObjectURL;
    window.HTMLAnchorElement.prototype.click = function (this: HTMLAnchorElement) {
      cliques.push({ href: this.getAttribute('href') ?? '', download: this.download });
    };
    URL.createObjectURL = () => 'blob:exemplo';
    URL.revokeObjectURL = () => {};
    try {
      const { unmount } = render(<ExemploArquivoModal exemplos={[EXEMPLO_PLANILHA_SINTETICA, EXEMPLO_BACKLOG_JSON]} onFechar={() => {}} />);
      fireClick(botao(document, 'Baixar .xlsx'));
      fireClick(document.querySelectorAll('[role="tab"]')[1]);
      fireClick(botao(document, 'Baixar .json'));
      assert.deepEqual(cliques, [
        { href: '/exemplos/orcamento-sintetico-exemplo.xlsx', download: 'orcamento-sintetico-exemplo.xlsx' },
        { href: 'blob:exemplo', download: 'backlog-exemplo.json' },
      ]);
      unmount();
    } finally {
      window.HTMLAnchorElement.prototype.click = clickOriginal;
      URL.createObjectURL = criarOriginal;
      URL.revokeObjectURL = revogarOriginal;
    }
  });

  await testCase('sem onUsar não há "Usar este exemplo"; clicar fora fecha', () => {
    let fechou = 0;
    const { unmount } = render(<ExemploArquivoModal exemplos={[EXEMPLO_BACKLOG_JSON]} onFechar={() => (fechou += 1)} />);
    assert.equal(botao(document, 'Usar este exemplo'), undefined);
    assert.equal(document.querySelectorAll('[role="tab"]').length, 0, 'um exemplo só não tem abas');
    const fundo = dialogo()?.parentElement as HTMLElement;
    act(() => {
      fundo.dispatchEvent(new window.MouseEvent('mousedown', { bubbles: true }));
    });
    assert.equal(fechou, 1);
    unmount();
  });

  console.log('\n--- Uso nas telas de importação ---');

  await testCase('DevFlow: "Usar este exemplo" preenche o JSON e o backlog fica válido', async () => {
    const { container, unmount } = render(<BacklogImportPanel onImportar={() => {}} />);
    fireClick(botao(container, 'Ver exemplo do arquivo'));
    await act(async () => {
      botao(document, 'Usar este exemplo').click();
    });
    assert.equal(dialogo(), null, 'o modal fecha depois de usar');
    assert.equal((container.querySelector('textarea') as HTMLTextAreaElement).value, texto(EXEMPLO_BACKLOG_JSON));
    assert.ok(container.querySelector('section[aria-label="Pré-visualização do backlog"]')?.textContent?.includes('Backlog válido'));
    assert.equal(botao(container, 'Importar backlog').disabled, false);
    unmount();
  });

  await testCase('ThesisFlow: abre no formato atual e usar o Markdown volta o painel para Markdown', async () => {
    const { container, unmount } = render(<TccImportPanel initialFormato="json" onImportar={() => {}} />);
    fireClick(botao(container, 'Ver exemplo do arquivo'));
    const abas = Array.from(document.querySelectorAll('[role="tab"]'));
    assert.equal(abas.find((aba) => aba.getAttribute('aria-selected') === 'true')?.textContent, 'Estrutura (JSON)');
    fireClick(abas.find((aba) => aba.textContent === 'Sumário (Markdown)') as Element);
    await act(async () => {
      botao(document, 'Usar este exemplo').click();
    });
    assert.equal(botao(container, 'Sumário (Markdown)').getAttribute('aria-checked'), 'true');
    assert.equal((container.querySelector('textarea') as HTMLTextAreaElement).value, texto(EXEMPLO_SUMARIO_MARKDOWN));
    assert.ok(container.querySelector('section[aria-label="Pré-visualização da estrutura"]')?.textContent?.includes('Estrutura válida'));
    unmount();
  });

  printSummary();
}

runTests();
