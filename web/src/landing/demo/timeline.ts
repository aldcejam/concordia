import { clamp01, easeInOut, lerp, segment } from '../lib/motion';
import { CHAPTERS, type Chapter } from './chapters';

/**
 * Cada capítulo abre com uma cartela verde com o título, que atravessa a tela como uma página rolando:
 * sobe por cima do fim do capítulo anterior, para no centro e sai por cima, revelando o novo capítulo.
 */
export const CARD_SECONDS = 3.5;
/** Frações da cartela: entrada termina em CARD_IN, saída começa em CARD_OUT. A troca de tela acontece com ela cobrindo tudo. */
const CARD_IN = 0.25;
const CARD_OUT = 0.72;

/** Duração de cada capítulo na linha do tempo, já com a cartela. */
export const CHAPTER_SPANS_SECONDS = CHAPTERS.map((chapter) => CARD_SECONDS + chapter.seconds);

export const TOTAL_SECONDS = CHAPTER_SPANS_SECONDS.reduce((total, seconds) => total + seconds, 0);

/** Fração da linha do tempo ocupada por cada capítulo. */
export const CHAPTER_SPANS: number[] = CHAPTER_SPANS_SECONDS.map((seconds) => seconds / TOTAL_SECONDS);

/** Início de cada capítulo (da cartela) no progresso global (0 a 1). */
export const CHAPTER_STARTS: number[] = CHAPTER_SPANS.reduce<number[]>((starts, _span, index) => {
  starts.push(index === 0 ? 0 : starts[index - 1] + CHAPTER_SPANS[index - 1]);
  return starts;
}, []);

/** Onde pular para "ir ao capítulo": a cartela parada no centro, com o título legível. */
export const CHAPTER_ENTRIES: number[] = CHAPTER_STARTS.map((start, index) =>
  index === 0 ? 0 : start + (((CARD_IN + CARD_OUT) / 2) * CARD_SECONDS) / TOTAL_SECONDS,
);

/**
 * Rolagem. O tempo (relógio, reprodução automática) e a rolagem da página não andam na mesma proporção:
 * o roteiro gasta 13 vh por segundo, e a cartela ganha muito mais rolagem do que os seus segundos valeriam.
 * É o freio da transição: a página rola na velocidade de sempre, mas a cartela avança devagar e para no título.
 */
const CONTENT_VH_PER_SECOND = 13;
const CARD_SCROLL_VH = 140;

interface Segment {
  time0: number;
  time1: number;
  scroll0: number;
  scroll1: number;
}

const RAW_SEGMENTS = CHAPTERS.flatMap((chapter) => [
  { seconds: CARD_SECONDS, vh: CARD_SCROLL_VH },
  { seconds: chapter.seconds, vh: chapter.seconds * CONTENT_VH_PER_SECOND },
]);

/** Altura de rolagem da demonstração inteira, em vh. */
export const TOTAL_SCROLL_VH = RAW_SEGMENTS.reduce((total, item) => total + item.vh, 0);

const SEGMENTS: Segment[] = RAW_SEGMENTS.reduce<Segment[]>((segments, item) => {
  const previous = segments[segments.length - 1];
  const time0 = previous?.time1 ?? 0;
  const scroll0 = previous?.scroll1 ?? 0;
  segments.push({ time0, time1: time0 + item.seconds / TOTAL_SECONDS, scroll0, scroll1: scroll0 + item.vh / TOTAL_SCROLL_VH });
  return segments;
}, []);

/** Trecho de rolagem da cartela de um capítulo (frações da rolagem da seção) e o ponto com o título parado no centro. */
export function cardScrollRange(index: number): { start: number; center: number; end: number } {
  const seg = SEGMENTS[index * 2];
  return { start: seg.scroll0, center: lerp(seg.scroll0, seg.scroll1, (CARD_IN + CARD_OUT) / 2), end: seg.scroll1 };
}

/** Progresso de tempo (0 a 1) correspondente a uma fração da rolagem da seção. */
export function timeAt(scrollFraction: number): number {
  const f = clamp01(scrollFraction);
  const seg = SEGMENTS.find((item) => f <= item.scroll1) ?? SEGMENTS[SEGMENTS.length - 1];
  return lerp(seg.time0, seg.time1, segment(f, seg.scroll0, seg.scroll1));
}

/** Fração da rolagem da seção correspondente a um progresso de tempo (0 a 1). */
export function scrollAt(timeFraction: number): number {
  const p = clamp01(timeFraction);
  const seg = SEGMENTS.find((item) => p <= item.time1) ?? SEGMENTS[SEGMENTS.length - 1];
  return lerp(seg.scroll0, seg.scroll1, segment(p, seg.time0, seg.time1));
}

export interface Located {
  /** Capítulo atual (trilho, título, passos). */
  index: number;
  /** Progresso do roteiro do capítulo atual; fica em 0 enquanto a cartela passa. */
  local: number;
  /** Capítulo cuja tela está montada: durante a entrada da cartela ainda é o anterior, parado no fim. */
  screenIndex: number;
  screenLocal: number;
  /** Posição vertical da cartela: 1 abaixo da tela, 0 cobrindo, -1 acima. null quando fora da cartela. */
  card: number | null;
}

export function locate(globalP: number): Located {
  let index = 0;
  for (let i = CHAPTERS.length - 1; i >= 0; i--) {
    if (globalP >= CHAPTER_STARTS[i]) {
      index = i;
      break;
    }
  }
  const elapsed = Math.max(0, globalP - CHAPTER_STARTS[index]) * TOTAL_SECONDS;
  const local = Math.min(1, Math.max(0, (elapsed - CARD_SECONDS) / CHAPTERS[index].seconds));

  if (elapsed >= CARD_SECONDS) {
    return { index, local, screenIndex: index, screenLocal: local, card: null };
  }

  const t = elapsed / CARD_SECONDS;
  // O primeiro capítulo já começa com a cartela cobrindo a tela: não há capítulo anterior para ela atravessar.
  if (t < CARD_IN && index > 0) {
    return { index, local: 0, screenIndex: index - 1, screenLocal: 1, card: 1 - easeInOut(segment(t, 0, CARD_IN)) };
  }
  return { index, local: 0, screenIndex: index, screenLocal: 0, card: -easeInOut(segment(t, CARD_OUT, 1)) };
}

/** Progresso global de um ponto do roteiro de um capítulo (depois da cartela). */
export const toGlobal = (index: number, local: number) =>
  CHAPTER_STARTS[index] + (CARD_SECONDS + local * CHAPTERS[index].seconds) / TOTAL_SECONDS;

export const activeStepIndex = (chapter: Chapter, local: number) =>
  chapter.steps.reduce((active, step, index) => (local >= step.at ? index : active), 0);
