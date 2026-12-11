import React, { useLayoutEffect, useRef, useState } from 'react';
import { BatteryFull, ChevronLeft, ChevronRight, LockKeyhole, RotateCw, Signal, Wifi } from 'lucide-react';
import { prefersReducedMotion } from '../lib/motion';
import type { DeviceSpec } from './devices';
import { IFrameRoot } from './IFrameRoot';

const BROWSER_BAR = 40;
const TABLET_BEZEL = 18;
const PHONE_BEZEL = 12;
const PHONE_STATUS = 44;

interface FrameGeometry {
  totalWidth: number;
  totalHeight: number;
  screenWidth: number;
  screenHeight: number;
}

function geometryOf(spec: DeviceSpec): FrameGeometry {
  if (spec.id === 'desktop') {
    return { totalWidth: spec.width + 2, totalHeight: spec.height + BROWSER_BAR + 2, screenWidth: spec.width, screenHeight: spec.height };
  }
  if (spec.id === 'tablet') {
    return {
      totalWidth: spec.width + TABLET_BEZEL * 2,
      totalHeight: spec.height + TABLET_BEZEL * 2,
      screenWidth: spec.width,
      screenHeight: spec.height,
    };
  }
  return {
    totalWidth: spec.width + PHONE_BEZEL * 2,
    totalHeight: spec.height + PHONE_BEZEL * 2,
    screenWidth: spec.width,
    screenHeight: spec.height - PHONE_STATUS,
  };
}

/**
 * Fio da cor da moldura por cima da borda da tela. A tela simulada e a cartela de capítulo são camadas separadas;
 * na borda arredondada e escalada, o antisserrilhado de cada uma deixaria vazar um fio claro do conteúdo de trás.
 */
const ScreenEdge: React.FC<{ className: string }> = ({ className }) => (
  <span className={`pointer-events-none absolute inset-0 ring-2 ring-inset ring-[#16201b] ${className}`} aria-hidden />
);

export interface DeviceFrameProps {
  spec: DeviceSpec;
  /** Caminho exibido na barra de endereço (desktop). */
  path: string;
  interactive: boolean;
  onDocument: (doc: Document | null) => void;
  /** Camada por cima da tela simulada (cartela de capítulo), recortada pela borda da tela. */
  overlay?: React.ReactNode;
  children: React.ReactNode;
}

/** Moldura do aparelho (navegador, tablet ou celular), escalada para caber no palco sem mudar a viewport interna. */
export const DeviceFrame: React.FC<DeviceFrameProps> = ({ spec, path, interactive, onDocument, overlay, children }) => {
  const boxRef = useRef<HTMLDivElement>(null);
  const sizedRef = useRef<HTMLDivElement>(null);
  const [available, setAvailable] = useState<{ width: number; height: number } | null>(null);
  const geometry = geometryOf(spec);

  useLayoutEffect(() => {
    const box = boxRef.current;
    if (!box) return;
    const measure = () => setAvailable({ width: box.clientWidth, height: box.clientHeight });
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(box);
    return () => observer.disconnect();
  }, []);

  useLayoutEffect(() => {
    if (prefersReducedMotion()) return;
    sizedRef.current?.animate(
      [
        { opacity: 0, transform: 'translateY(8px) scale(0.97)' },
        { opacity: 1, transform: 'none' },
      ],
      { duration: 280, easing: 'cubic-bezier(.2,.8,.2,1)' },
    );
  }, [spec.id]);

  const scale = available
    ? Math.min(1, available.width / geometry.totalWidth, available.height / geometry.totalHeight)
    : 0;

  const screen = (
    <div className="relative" style={{ width: geometry.screenWidth, height: geometry.screenHeight }}>
      <IFrameRoot
        width={geometry.screenWidth}
        height={geometry.screenHeight}
        title={`Simulação do Concordia em ${spec.label.toLowerCase()}`}
        interactive={interactive}
        onDocument={onDocument}
      >
        {children}
      </IFrameRoot>
      {/* No modo "assistir" a rolagem e os cliques ficam com a página, e não com a tela simulada. */}
      {!interactive && <div className="absolute inset-0" aria-hidden />}
      {/* No tablet e no celular, 1px além da tela: a moldura recorta, e o conteúdo de trás não vaza no antisserrilhado.
          No desktop a janela do navegador tem borda própria, que a cartela não deve cobrir. */}
      {overlay && (
        <div className={`pointer-events-none absolute overflow-hidden ${spec.id === 'desktop' ? 'inset-0' : '-inset-px'}`}>{overlay}</div>
      )}
    </div>
  );

  return (
    <div ref={boxRef} className="relative flex min-h-0 w-full flex-1 items-center justify-center">
      <div
        ref={sizedRef}
        className="relative"
        style={{
          width: geometry.totalWidth * scale,
          height: geometry.totalHeight * scale,
          visibility: scale > 0 ? 'visible' : 'hidden',
        }}
      >
        <div
          className="absolute left-0 top-0"
          style={{ width: geometry.totalWidth, height: geometry.totalHeight, transform: `scale(${scale})`, transformOrigin: 'top left' }}
        >
          {spec.id === 'desktop' && (
            <div className="overflow-hidden rounded-[14px] border border-foreground/15 bg-card shadow-2xl">
              <div className="flex items-center gap-4 border-b border-border bg-muted px-4" style={{ height: BROWSER_BAR }}>
                <div className="flex gap-2" aria-hidden>
                  <span className="size-3 rounded-full bg-border" />
                  <span className="size-3 rounded-full bg-border" />
                  <span className="size-3 rounded-full bg-border" />
                </div>
                <div className="flex items-center gap-1 text-muted-foreground" aria-hidden>
                  <ChevronLeft className="size-4" />
                  <ChevronRight className="size-4 opacity-50" />
                  <RotateCw className="ml-1 size-3.5" />
                </div>
                <div className="mx-auto flex h-7 w-[52%] items-center justify-center gap-2 rounded-full border border-border bg-card px-3 font-mono text-xs text-muted-foreground">
                  <LockKeyhole className="size-3" aria-hidden />
                  <span className="truncate">
                    concordia.local<span className="text-foreground">{path}</span>
                  </span>
                </div>
                <span className="w-[86px]" aria-hidden />
              </div>
              {screen}
            </div>
          )}

          {spec.id === 'tablet' && (
            <div className="relative rounded-[42px] bg-[#16201b] shadow-2xl ring-1 ring-black/30" style={{ padding: TABLET_BEZEL }}>
              <span className="absolute left-1/2 top-[7px] size-1.5 -translate-x-1/2 rounded-full bg-white/20" aria-hidden />
              <div className="relative overflow-hidden rounded-[24px]">
                {screen}
                <ScreenEdge className="rounded-[24px]" />
              </div>
            </div>
          )}

          {spec.id === 'phone' && (
            <div className="relative rounded-[58px] bg-[#16201b] shadow-2xl ring-1 ring-black/30" style={{ padding: PHONE_BEZEL }}>
              <div className="relative overflow-hidden rounded-[46px] bg-primary-deep">
                <div className="relative flex items-center justify-between px-8 text-[14px] font-bold text-white" style={{ height: PHONE_STATUS }}>
                  <span className="font-mono">9:41</span>
                  <span className="absolute left-1/2 top-2.5 h-7 w-28 -translate-x-1/2 rounded-full bg-black" aria-hidden />
                  <span className="flex items-center gap-1.5" aria-hidden>
                    <Signal className="size-3.5" />
                    <Wifi className="size-3.5" />
                    <BatteryFull className="size-4" />
                  </span>
                </div>
                {screen}
                <span className="pointer-events-none absolute bottom-2 left-1/2 h-1 w-32 -translate-x-1/2 rounded-full bg-foreground/40" aria-hidden />
                <ScreenEdge className="rounded-[46px]" />
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
