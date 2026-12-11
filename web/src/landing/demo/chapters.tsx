/**
 * Roteiro dos cinco capítulos. Cada um descreve a tela em função do progresso local `p` (0 a 1): qual fase
 * renderizar, por onde o cursor passa e como a tela rola. Nada aqui guarda estado; rolar para trás refaz tudo.
 */
import React from 'react';
import {
  ADIANTAMENTOS,
  ARQUIVO_NOME,
  ATRASOS_REGISTRADOS,
  DEPENDENCIAS_ANTES,
  DEPENDENCIAS_DEPOIS,
  DIAS_ATRASO,
  ETAPA_ADIANTADA_ID,
  ETAPA_SELECIONADA_ID,
  ETAPAS_ANTES,
  ETAPAS_DEPOIS,
  MACRO_DRENAGEM,
  MOTIVO_ATRASO,
  MOTIVO_PADRAO,
  OBRA_NOME,
  RESULTADO_ANALISE,
  SEM_ADIANTAMENTOS,
  SEM_ATRASOS,
  TRILHA,
  TRILHA_REORDENADA,
  VINCULO_CRIADO,
} from '../data/demoObra';
import { segment, typed } from '../lib/motion';
import { clickOn, focusIn, typeInto, type PuppetAction } from './puppetActions';
import type { CursorPlan, ScrollKey } from './script';
import { DelayModal } from './screens/DelayModal';
import { DepsScreen } from './screens/DepsScreen';
import { ImportScreen, type ImportPhase } from './screens/ImportScreen';
import { TrailScreen } from './screens/TrailScreen';

export interface ChapterStep {
  at: number;
  title: string;
  text: string;
}

export interface Chapter {
  id: string;
  uc: string;
  title: string;
  summary: string;
  /** Caminho mostrado na barra de endereço do navegador simulado. */
  path: string;
  /** Duração no "vídeo"; também define quanto o capítulo ocupa da rolagem. */
  seconds: number;
  /** Capítulos com a mesma tela reaproveitam a instância (a trilha continua de onde parou). */
  screen: 'import' | 'deps' | 'trail';
  steps: ChapterStep[];
  cursor: CursorPlan;
  scroll: ScrollKey[];
  dragLabel?: string;
  render: (p: number) => React.ReactNode;
}

const TOUCH: ScrollKey['only'] = ['tablet', 'phone'];

/* ---------- 1. Importar ---------- */

const importar: Chapter = {
  id: 'importar',
  uc: 'UC-OBR-001',
  title: 'Importe o orçamento',
  summary: 'Solte a planilha SINAPI, analítica ou sintética, ou a EAP em CSV. O Concordia valida o arquivo, monta a EAP com valores e pesos e cria a obra.',
  path: '/obras/nova',
  seconds: 30,
  screen: 'import',
  dragLabel: ARQUIVO_NOME,
  steps: [
    { at: 0, title: 'Arraste a planilha', text: 'Excel (.xlsx ou .xls) ou CSV, direto na área de envio.' },
    { at: 0.22, title: 'Validação antes de gravar', text: 'Se algo estiver errado, o relatório aponta a linha e a coluna.' },
    { at: 0.3, title: 'Revise a EAP', text: 'Macroetapas, subetapas, valor com BDI e o peso de cada serviço no total.' },
    { at: 0.58, title: 'Gere a trilha', text: 'Um clique cria a obra com toda a estrutura, pronta para acompanhar.' },
  ],
  cursor: {
    start: { vx: 0.9, vy: 0.16 },
    drag: { from: 0, to: 0.22 },
    keys: [
      { from: 0.04, to: 0.19, target: { sel: '[data-demo="dropzone"] label' } },
      { from: 0.23, to: 0.29, target: { vx: 0.84, vy: 0.5 } },
      { from: 0.36, to: 0.42, target: { sel: 'button[aria-label$="4 DRENAGEM PLUVIAL"]' }, click: true },
      { from: 0.44, to: 0.47, target: { sel: 'button[aria-label$="4.1 REDE DE GALERIAS"]' }, click: true },
      { from: 0.5, to: 0.56, target: { sel: '[role="tree"] span[title^="CAIXA DE BOCA"]', ax: 0.25 } },
      { from: 0.63, to: 0.7, target: { sel: '[data-demo="importar"]' }, click: true },
      { from: 0.86, to: 0.95, target: { sel: '[data-demo="abrir-dependencias"]' }, click: true },
    ],
  },
  scroll: [
    { from: 0.31, to: 0.38, target: { sel: 'ul[role="tree"]', offset: 150 } },
    { from: 0.58, to: 0.63, target: { sel: '[data-demo="revisao"]', offset: 16 }, only: ['desktop'] },
    { from: 0.58, to: 0.63, target: { sel: 'form[aria-label="Dados da obra"]', offset: 16 }, only: TOUCH },
    { from: 0.78, to: 0.84, target: { top: 0 } },
    { from: 0.86, to: 0.9, target: { sel: '[data-demo="abrir-dependencias"]', align: 'center' }, only: TOUCH },
  ],
  render: (p) => {
    const phase: ImportPhase =
      p < 0.14 ? 'vazio' : p < 0.22 ? 'arrastando' : p < 0.3 ? 'validando' : p < 0.7 ? 'revisao' : p < 0.78 ? 'importando' : 'concluido';
    const eapAberta = p >= 0.47 ? 2 : p >= 0.42 ? 1 : 0;
    return <ImportScreen phase={phase} eapAberta={eapAberta} />;
  },
};

/* ---------- 2. Dependências ---------- */

const NAV_FILTER = 'nav[aria-label="Etapas da obra"] input[type="search"]';
const PICKER = '[role="combobox"]';
const LINK_FORM = 'form[aria-label="Adicionar predecessora"]';
const puppetCache = new Map<string, PuppetAction[]>();

const dependencias: Chapter = {
  id: 'dependencias',
  uc: 'UC-OBR-006',
  title: 'Amarre as dependências',
  summary: 'Diga o que precisa acontecer antes do quê. Uma etapa com predecessora pendente fica travada na trilha, e vínculos que fechariam um ciclo são recusados.',
  path: '/obras/campus-norte/dependencias',
  seconds: 30,
  screen: 'deps',
  steps: [
    { at: 0, title: 'Encontre a etapa', text: 'Filtre por código EAP, nome ou macroetapa.' },
    { at: 0.42, title: 'Escolha a predecessora', text: 'Busque pelo nome ou pelo código, sem decorar a planilha.' },
    { at: 0.66, title: 'Defina o vínculo', text: 'Fim → início, início → início ou fim → fim, com desfasamento em dias.' },
    { at: 0.8, title: 'A trilha se ajusta', text: 'Com a predecessora pendente, a etapa fica bloqueada e entra na matriz de dependências.' },
  ],
  cursor: {
    start: { vx: 0.5, vy: 0.35 },
    keys: [
      { from: 0.04, to: 0.11, target: { sel: NAV_FILTER, ax: 0.3 }, click: true },
      { from: 0.28, to: 0.33, target: { sel: 'nav[aria-label="Etapas da obra"] button', text: '4.1.4' }, click: true },
      { from: 0.42, to: 0.47, target: { sel: PICKER, ax: 0.3 }, click: true },
      { from: 0.6, to: 0.64, target: { sel: '[role="option"]', text: '4.1.2', ax: 0.3 }, click: true },
      { from: 0.66, to: 0.7, target: { sel: `${LINK_FORM} select` } },
      { from: 0.7, to: 0.74, target: { sel: `${LINK_FORM} button[type="submit"]` }, click: true },
      { from: 0.8, to: 0.85, target: { sel: '[data-demo="sucesso-vinculo"]', ax: 0.3 } },
      { from: 0.88, to: 0.93, target: { sel: '[data-demo="matriz"] tr', text: '4.1.4', ax: 0.35 } },
      { from: 0.94, to: 0.97, target: { sel: '[data-demo="ver-trilha"]' }, click: true },
    ],
  },
  scroll: [
    { from: 0.36, to: 0.42, target: { sel: LINK_FORM, offset: 150 } },
    { from: 0.8, to: 0.85, target: { top: 0 } },
    { from: 0.87, to: 0.93, target: { sel: '[data-demo="matriz"]', offset: 24 } },
    { from: 0.94, to: 0.97, target: { top: 0 } },
  ],
  render: (p) => {
    const navQuery = typed('reaterro', segment(p, 0.14, 0.26));
    const selected = p >= 0.34;
    const linked = p >= 0.8;
    const pickOpen = p >= 0.48 && !linked;
    const pickQuery = typed('tubo', segment(p, 0.52, 0.6));
    const picked = p >= 0.65;
    const adding = p >= 0.75 && !linked;
    const phaseKey = [navQuery, selected, pickOpen, pickQuery, picked, adding, linked].join('|');

    let actions = puppetCache.get(phaseKey);
    if (!actions) {
      actions = [];
      if (navQuery) actions.push(typeInto(NAV_FILTER, navQuery));
      if (pickOpen) {
        actions.push(focusIn(PICKER));
        if (pickQuery) actions.push(typeInto(PICKER, pickQuery));
        if (picked) actions.push(clickOn('[role="option"]', '4.1.2'));
      }
      puppetCache.set(phaseKey, actions);
    }

    return (
      <DepsScreen
        etapas={linked ? ETAPAS_DEPOIS : ETAPAS_ANTES}
        dependencias={linked ? DEPENDENCIAS_DEPOIS : DEPENDENCIAS_ANTES}
        selectedId={selected ? ETAPA_SELECIONADA_ID : null}
        adding={adding}
        sucesso={linked ? VINCULO_CRIADO : null}
        phaseKey={phaseKey}
        actions={actions}
      />
    );
  },
};

/* ---------- 3. Trilha ---------- */

const trilha: Chapter = {
  id: 'trilha',
  uc: 'UC-OBR-002',
  title: 'Acompanhe pela trilha',
  summary: 'Cada macroetapa vira um trecho e cada serviço, um nó. Dá para ver de longe o que está pronto, o que anda e o que está travado.',
  path: '/obras/campus-norte',
  seconds: 22,
  screen: 'trail',
  steps: [
    { at: 0, title: 'A obra num relance', text: 'Serviços, concluídos, alertas e bloqueios no topo, com o orçamento total.' },
    { at: 0.08, title: 'Uma aba por macroetapa', text: 'A EAP importada vira os trechos da trilha.' },
    { at: 0.24, title: 'Cada serviço, um nó', text: 'Percentual medido, quantidade executada e valor orçado, lado a lado.' },
    { at: 0.44, title: 'Bloqueios à vista', text: 'A etapa que espera mostra o código da predecessora pendente.' },
  ],
  cursor: {
    start: { vx: 0.6, vy: 0.25 },
    keys: [
      { from: 0.08, to: 0.17, target: { sel: `[data-root="${MACRO_DRENAGEM}"]` }, click: true },
      { from: 0.3, to: 0.38, target: { sel: '[data-node="4.1.2"] [data-pill]' } },
      { from: 0.48, to: 0.58, target: { sel: '[data-node="4.1.4"] [data-pill]' } },
      { from: 0.76, to: 0.9, target: { sel: '[data-node="4.1.3"] [data-demo="indicar-atraso"]' } },
    ],
  },
  scroll: [
    { from: 0.24, to: 0.36, target: { sel: '[data-node="4.1.2"]', align: 'center' } },
    { from: 0.44, to: 0.56, target: { sel: '[data-node="4.1.4"]', align: 'center' } },
    { from: 0.7, to: 0.82, target: { sel: '[data-node="4.1.3"]', align: 'center' } },
  ],
  render: (p) => [
    <TrailScreen
      key="trail"
      obraDescricao={OBRA_NOME}
      stages={TRILHA}
      activeRootId={p >= 0.18 ? MACRO_DRENAGEM : null}
      revealTabId={MACRO_DRENAGEM}
      revealT={segment(p, 0.03, 0.12)}
      delays={SEM_ATRASOS}
      adiantadas={SEM_ADIANTAMENTOS}
    />,
  ],
};

/* ---------- 4. Atraso e análise ---------- */

const atraso: Chapter = {
  id: 'atraso',
  uc: 'UC-OBR-004',
  title: 'Registre o atraso',
  summary: 'Informe o motivo e quantos dias a etapa vai atrasar. O Concordia cruza o cronograma com as dependências e sugere o que dá para adiantar.',
  path: '/obras/campus-norte',
  seconds: 28,
  screen: 'trail',
  steps: [
    { at: 0, title: 'Aponte o atraso', text: 'Direto no card da etapa, sem sair da trilha.' },
    { at: 0.13, title: 'Conte o que houve', text: 'Motivo e dias estimados de atraso.' },
    { at: 0.55, title: 'Análise do cronograma', text: 'Só entram etapas não iniciadas, sem bloqueio e que não dependem da atrasada.' },
    { at: 0.7, title: 'Sugestões justificadas', text: 'Até três opções com parecer da IA. Sem IA disponível, uma análise local ordena por valor orçado.' },
  ],
  cursor: {
    start: { sel: '[data-node="4.1.3"] [data-demo="indicar-atraso"]' },
    keys: [
      { from: 0, to: 0.04, target: { sel: '[data-node="4.1.3"] [data-demo="indicar-atraso"]' }, click: true },
      { from: 0.08, to: 0.13, target: { sel: '#motivo', ax: 0.35 }, click: true },
      { from: 0.37, to: 0.42, target: { sel: '#diasAtraso', ax: 0.4 }, click: true },
      { from: 0.48, to: 0.55, target: { sel: '[role="dialog"] button[type="submit"]' }, click: true },
      { from: 0.76, to: 0.9, target: { sel: '[data-demo="adiantar-0"]' } },
    ],
  },
  scroll: [
    { from: 0, to: 0, target: { sel: '[data-node="4.1.3"]', align: 'center' } },
    { from: 0.74, to: 0.86, target: { sel: '[data-demo="sugestao-0"]', offset: 12 }, container: '[data-demo="modal-body"]' },
  ],
  render: (p) => {
    const phase = p < 0.56 ? 'form' : p < 0.7 ? 'loading' : 'result';
    return [
      <TrailScreen
        key="trail"
        obraDescricao={OBRA_NOME}
        stages={TRILHA}
        activeRootId={MACRO_DRENAGEM}
        revealTabId={MACRO_DRENAGEM}
        delays={phase === 'result' ? ATRASOS_REGISTRADOS : SEM_ATRASOS}
        adiantadas={SEM_ADIANTAMENTOS}
      />,
      p >= 0.06 && (
        <DelayModal
          key="modal"
          etapa={{ nome: RESULTADO_ANALISE.etapaAtrasadaNome, codigoEap: RESULTADO_ANALISE.etapaAtrasadaCodigo }}
          phase={phase}
          motivo={p < 0.14 ? MOTIVO_PADRAO : typed(MOTIVO_ATRASO, segment(p, 0.16, 0.36))}
          dias={p < 0.43 ? '5' : p < 0.46 ? '' : String(DIAS_ATRASO)}
          focused={p >= 0.13 && p < 0.42 ? 'motivo' : p >= 0.42 && p < 0.55 ? 'dias' : null}
          resultado={RESULTADO_ANALISE}
        />
      ),
    ];
  },
};

/* ---------- 5. Adiantar ---------- */

const adiantar: Chapter = {
  id: 'adiantar',
  uc: 'UC-OBR-005',
  title: 'Adiante sem parar a obra',
  summary: 'Escolha uma sugestão e ela entra na trilha logo depois da etapa atrasada. A equipe muda de frente e a obra continua andando.',
  path: '/obras/campus-norte',
  seconds: 20,
  screen: 'trail',
  steps: [
    { at: 0, title: 'Escolha a sugestão', text: 'Um clique em “Adiantar esta etapa”.' },
    { at: 0.08, title: 'Entra logo após o atraso', text: 'A etapa sobe na trilha, marcada em dourado.' },
    { at: 0.42, title: 'Atraso registrado', text: 'O card mostra os dias e o motivo, e o painel soma o alerta.' },
  ],
  cursor: {
    start: { sel: '[data-demo="adiantar-0"]' },
    keys: [
      { from: 0, to: 0.05, target: { sel: '[data-demo="adiantar-0"]' }, click: true },
      { from: 0.22, to: 0.34, target: { sel: '[data-node="6.1.1"] [data-pill]' } },
      { from: 0.42, to: 0.52, target: { sel: '[data-node="4.1.3"] [data-delay]', ax: 0.3 } },
      { from: 0.66, to: 0.8, target: { sel: '[data-stat="alertas"]' } },
    ],
  },
  scroll: [
    { from: 0, to: 0, target: { sel: '[data-node="4.1.3"]', align: 'center' } },
    { from: 0, to: 0, target: { sel: '[data-demo="sugestao-0"]', offset: 12 }, container: '[data-demo="modal-body"]' },
    { from: 0.12, to: 0.32, target: { sel: '[data-node="6.1.1"]', align: 'center' } },
    { from: 0.6, to: 0.74, target: { top: 0 } },
  ],
  render: (p) => {
    const moved = p >= 0.08;
    return [
      <TrailScreen
        key="trail"
        obraDescricao={OBRA_NOME}
        stages={moved ? TRILHA_REORDENADA : TRILHA}
        activeRootId={MACRO_DRENAGEM}
        revealTabId={MACRO_DRENAGEM}
        delays={ATRASOS_REGISTRADOS}
        adiantadas={moved ? ADIANTAMENTOS : SEM_ADIANTAMENTOS}
        arrivingId={moved ? ETAPA_ADIANTADA_ID : null}
        arrivingT={segment(p, 0.1, 0.32)}
      />,
      !moved && (
        <DelayModal
          key="modal"
          etapa={{ nome: RESULTADO_ANALISE.etapaAtrasadaNome, codigoEap: RESULTADO_ANALISE.etapaAtrasadaCodigo }}
          phase="result"
          motivo={MOTIVO_ATRASO}
          dias={String(DIAS_ATRASO)}
          focused={null}
          resultado={RESULTADO_ANALISE}
        />
      ),
    ];
  },
};

export const CHAPTERS: Chapter[] = [importar, dependencias, trilha, atraso, adiantar];
