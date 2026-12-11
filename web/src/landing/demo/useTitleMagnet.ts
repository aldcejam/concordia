import { useEffect, type MutableRefObject, type RefObject } from 'react';
import { prefersReducedMotion } from '../lib/motion';
import { readProgress, scrollPosition } from '../lib/scrollProgress';
import { CHAPTERS } from './chapters';
import { cardScrollRange } from './timeline';

/** Tempo sem rolagem para considerar que a pessoa parou. */
const IDLE_MS = 160;
/** Margem, em fração do trecho da cartela, antes da qual o ímã ainda não pega. */
const EDGE = 0.1;

/**
 * Ímã do título: quando a pessoa para de rolar chegando numa cartela, a página desliza até o título parado no centro.
 * Só puxa no sentido em que ela vinha (descendo, antes do centro; subindo, depois dele), então a rolagem seguinte
 * no mesmo sentido sai da cartela normalmente, sem ficar presa.
 */
export function useTitleMagnet(
  sectionRef: RefObject<HTMLElement>,
  enabled: boolean,
  suppressUntil: MutableRefObject<number>,
) {
  useEffect(() => {
    if (!enabled) return;
    let lastY = window.scrollY;
    let direction = 0;
    let timer = 0;

    const settle = () => {
      const section = sectionRef.current;
      if (!section || performance.now() < suppressUntil.current || direction === 0) return;
      const f = readProgress(section);
      for (let i = 1; i < CHAPTERS.length; i++) {
        const { start, center, end } = cardScrollRange(i);
        const margin = (end - start) * EDGE;
        const arriving =
          (direction > 0 && f >= start + margin && f < center) || (direction < 0 && f > center && f <= end - margin);
        if (!arriving) continue;
        const top = scrollPosition(section, center);
        if (Math.abs(top - window.scrollY) < 2) return;
        suppressUntil.current = performance.now() + 900;
        window.scrollTo({ top, behavior: prefersReducedMotion() ? 'auto' : 'smooth' });
        return;
      }
    };

    const onScroll = () => {
      const y = window.scrollY;
      if (y !== lastY) direction = Math.sign(y - lastY);
      lastY = y;
      window.clearTimeout(timer);
      timer = window.setTimeout(settle, IDLE_MS);
    };

    window.addEventListener('scroll', onScroll, { passive: true });
    return () => {
      window.removeEventListener('scroll', onScroll);
      window.clearTimeout(timer);
    };
  }, [enabled, sectionRef, suppressUntil]);
}
