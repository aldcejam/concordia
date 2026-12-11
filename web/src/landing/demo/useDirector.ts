import { useCallback, useEffect, useLayoutEffect, useRef } from 'react';
import type { DeviceId } from '../device/devices';
import { applyScroll, evaluateCursor, type CursorPlan, type ScrollKey } from './script';

export interface DirectorInput {
  doc: Document | null;
  plan: CursorPlan;
  scroll: ScrollKey[];
  p: number;
  device: DeviceId;
  /** No modo "explorar" o roteiro solta a tela: sem cursor e com rolagem livre. */
  paused: boolean;
}

/**
 * Aplica, a cada quadro, a rolagem e o cursor do roteiro na tela simulada. Roda num laço de rAF além do
 * layout effect porque o layout muda sozinho (transições, componentes que se reorganizam, troca de aparelho).
 */
export function useDirector(input: DirectorInput, cursorRef: React.RefObject<HTMLDivElement>) {
  const latest = useRef(input);
  latest.current = input;

  const apply = useCallback(() => {
    const { doc, plan, scroll, p, device, paused } = latest.current;
    const cursor = cursorRef.current;
    if (!doc?.documentElement) return;

    doc.documentElement.style.overflow = paused ? 'auto' : 'hidden';
    if (paused) {
      if (cursor) cursor.style.opacity = '0';
      return;
    }

    applyScroll(doc, scroll, p, device);
    if (!cursor) return;

    const frame = evaluateCursor(doc, plan, p, device);
    cursor.style.opacity = '1';
    cursor.style.transform = `translate3d(${frame.x.toFixed(1)}px, ${frame.y.toFixed(1)}px, 0)`;

    const ripple = cursor.querySelector<HTMLElement>('[data-part="ripple"]');
    const pointer = cursor.querySelector<HTMLElement>('[data-part="pointer"]');
    const chip = cursor.querySelector<HTMLElement>('[data-part="chip"]');
    if (ripple) {
      ripple.style.opacity = frame.press === null ? '0' : String(1 - frame.press);
      ripple.style.transform = `scale(${frame.press === null ? 0.4 : 0.4 + frame.press * 0.9})`;
    }
    if (pointer) pointer.style.transform = frame.press !== null && frame.press < 0.4 ? 'scale(0.84)' : 'scale(1)';
    if (chip) chip.style.display = frame.dragging ? 'inline-flex' : 'none';
  }, [cursorRef]);

  useLayoutEffect(() => {
    apply();
  });

  useEffect(() => {
    let frameId = 0;
    const loop = () => {
      apply();
      frameId = requestAnimationFrame(loop);
    };
    frameId = requestAnimationFrame(loop);
    return () => cancelAnimationFrame(frameId);
  }, [apply]);
}
