import { useEffect, useRef, useState, type RefObject } from 'react';
import { clamp01, prefersReducedMotion } from './motion';

/** Altura da barra superior fixa da landing (h-16). */
export const TOPBAR_HEIGHT = 64;

function geometry(section: HTMLElement) {
  const origin = section.getBoundingClientRect().top + window.scrollY - TOPBAR_HEIGHT;
  const scrollable = Math.max(1, section.offsetHeight - (window.innerHeight - TOPBAR_HEIGHT));
  return { origin, scrollable };
}

export function readProgress(section: HTMLElement): number {
  const { origin, scrollable } = geometry(section);
  return clamp01((window.scrollY - origin) / scrollable);
}

export function scrollToProgress(section: HTMLElement, p: number, behavior: ScrollBehavior = 'smooth') {
  const { origin, scrollable } = geometry(section);
  window.scrollTo({ top: origin + clamp01(p) * scrollable, behavior });
}

export function scrollPosition(section: HTMLElement, p: number): number {
  const { origin, scrollable } = geometry(section);
  return origin + clamp01(p) * scrollable;
}

/**
 * Progresso (0 a 1) da rolagem dentro da seção, suavizado quadro a quadro para que a roda do mouse, que anda
 * aos saltos, vire um movimento contínuo, como um vídeo.
 */
export function useScrollProgress(ref: RefObject<HTMLElement>): number {
  const [progress, setProgress] = useState(0);
  const target = useRef(0);
  const current = useRef(0);
  const frame = useRef(0);

  useEffect(() => {
    const reduced = prefersReducedMotion();
    const tick = () => {
      const diff = target.current - current.current;
      current.current = reduced || Math.abs(diff) < 0.00004 ? target.current : current.current + diff * 0.16;
      setProgress(current.current);
      frame.current = current.current === target.current ? 0 : requestAnimationFrame(tick);
    };
    const onScroll = () => {
      if (!ref.current) return;
      target.current = readProgress(ref.current);
      if (!frame.current) frame.current = requestAnimationFrame(tick);
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll);
    return () => {
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onScroll);
      cancelAnimationFrame(frame.current);
      frame.current = 0;
    };
  }, [ref]);

  return progress;
}
