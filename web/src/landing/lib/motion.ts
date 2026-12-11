/** Funções puras de tempo: toda a demonstração é uma função do progresso de rolagem (0 a 1). */

export const clamp01 = (value: number): number => Math.min(1, Math.max(0, value));

/** Progresso local (0 a 1) de `p` dentro da janela [start, end]. */
export const segment = (p: number, start: number, end: number): number => {
  if (end <= start) return p >= end ? 1 : 0;
  return clamp01((p - start) / (end - start));
};

export const easeInOut = (t: number): number => (t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2);

export const lerp = (from: number, to: number, t: number): number => from + (to - from) * t;

/** Texto "digitado" até a fração `t`. */
export const typed = (text: string, t: number): string => text.slice(0, Math.round(text.length * clamp01(t)));

export const prefersReducedMotion = (): boolean =>
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
