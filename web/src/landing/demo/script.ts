import type { DeviceId } from '../device/devices';
import { easeInOut, lerp, segment } from '../lib/motion';

/**
 * Roteiro da demonstração, no estilo de keyframes de um editor de vídeo. Cada movimento tem uma janela
 * [from, to] em progresso local do capítulo; antes dela o cursor (ou a rolagem) fica parado no destino anterior.
 * Alvos são resolvidos no DOM vivo do iframe a cada quadro, então o mesmo roteiro serve para qualquer aparelho.
 */
export interface ElementTarget {
  sel: string;
  /** Filtra pelos elementos cujo texto contém este trecho. */
  text?: string;
  /** Ponto de ancoragem dentro do retângulo (0 a 1); padrão: centro. */
  ax?: number;
  ay?: number;
}

export interface ViewportTarget {
  vx: number;
  vy: number;
}

export type CursorTarget = ElementTarget | ViewportTarget;

export interface CursorKey {
  from: number;
  to: number;
  target: CursorTarget;
  click?: boolean;
  only?: DeviceId[];
}

export type ScrollTarget = { sel: string; text?: string; align?: 'start' | 'center'; offset?: number } | { top: number };

export interface ScrollKey {
  from: number;
  to: number;
  target: ScrollTarget;
  /** Seletor do contêiner rolável; sem ele, rola o documento da tela simulada. */
  container?: string;
  only?: DeviceId[];
}

export interface CursorPlan {
  start: CursorTarget;
  keys: CursorKey[];
  /** Janela em que o cursor arrasta um arquivo. */
  drag?: { from: number; to: number };
}

export interface CursorFrame {
  x: number;
  y: number;
  /** 0 a 1 enquanto o "toque" do último clique se expande; null fora dessa janela. */
  press: number | null;
  dragging: boolean;
}

const CLICK_WINDOW = 0.04;

export function findElement(doc: Document, sel: string, text?: string): HTMLElement | null {
  const nodes = doc.querySelectorAll<HTMLElement>(sel);
  for (const node of Array.from(nodes)) {
    if (text && !(node.textContent ?? '').includes(text)) continue;
    const rect = node.getBoundingClientRect();
    if (rect.width === 0 && rect.height === 0) continue;
    return node;
  }
  return null;
}

function pointOf(doc: Document, target: CursorTarget): { x: number; y: number } | null {
  const win = doc.defaultView;
  if (!win) return null;
  if ('vx' in target) return { x: win.innerWidth * target.vx, y: win.innerHeight * target.vy };
  const element = findElement(doc, target.sel, target.text);
  if (!element) return null;
  const rect = element.getBoundingClientRect();
  return { x: rect.left + rect.width * (target.ax ?? 0.5), y: rect.top + rect.height * (target.ay ?? 0.5) };
}

const appliesTo = (only: DeviceId[] | undefined, device: DeviceId) => !only || only.includes(device);

export function evaluateCursor(doc: Document, plan: CursorPlan, p: number, device: DeviceId): CursorFrame {
  const win = doc.defaultView;
  let position = pointOf(doc, plan.start) ?? { x: (win?.innerWidth ?? 0) / 2, y: (win?.innerHeight ?? 0) / 2 };
  let press: number | null = null;

  for (const key of plan.keys) {
    if (!appliesTo(key.only, device)) continue;
    if (p < key.from) break;
    const destination = pointOf(doc, key.target) ?? position;
    const t = easeInOut(segment(p, key.from, key.to));
    position = { x: lerp(position.x, destination.x, t), y: lerp(position.y, destination.y, t) };
    if (key.click && p >= key.to && p - key.to < CLICK_WINDOW) press = (p - key.to) / CLICK_WINDOW;
  }

  const dragging = Boolean(plan.drag && p >= plan.drag.from && p < plan.drag.to);
  return { ...position, press, dragging };
}

function scrollValue(doc: Document, scroller: Element, target: ScrollTarget, isDocument: boolean): number | null {
  const win = doc.defaultView;
  if (!win) return null;
  const viewHeight = isDocument ? win.innerHeight : scroller.clientHeight;
  const max = Math.max(0, scroller.scrollHeight - viewHeight);
  if ('top' in target) return Math.min(max, target.top);
  const element = findElement(doc, target.sel, target.text);
  if (!element) return null;
  const rect = element.getBoundingClientRect();
  const viewTop = isDocument ? 0 : scroller.getBoundingClientRect().top;
  // Posição absoluta do alvo no conteúdo: invariante à rolagem atual (evite mirar elementos sticky).
  const absolute = rect.top - viewTop + scroller.scrollTop;
  const desired = target.align === 'center' ? absolute - (viewHeight - rect.height) / 2 : absolute - (target.offset ?? 0);
  return Math.max(0, Math.min(max, desired));
}

/** Aplica a rolagem do roteiro no documento (e nos contêineres internos) da tela simulada. */
export function applyScroll(doc: Document, keys: ScrollKey[], p: number, device: DeviceId) {
  const containers = new Map<string, ScrollKey[]>();
  keys.forEach((key) => {
    if (!appliesTo(key.only, device)) return;
    const id = key.container ?? '';
    containers.set(id, [...(containers.get(id) ?? []), key]);
  });
  if (!containers.has('')) containers.set('', []);

  containers.forEach((group, id) => {
    const isDocument = id === '';
    const scroller = isDocument ? doc.scrollingElement : doc.querySelector(id);
    if (!scroller) return;
    let value = 0;
    for (const key of group) {
      if (p < key.from) break;
      const destination = scrollValue(doc, scroller, key.target, isDocument) ?? value;
      value = lerp(value, destination, easeInOut(segment(p, key.from, key.to)));
    }
    if (Math.abs(scroller.scrollTop - value) > 0.5) scroller.scrollTop = value;
  });
}
