import React, { useRef } from 'react';
import { Pause, Play } from 'lucide-react';
import { cn } from '@/utils/cn';
import { clamp01 } from '../lib/motion';
import { CHAPTERS } from './chapters';
import { CHAPTER_STARTS, TOTAL_SECONDS } from './timeline';

const clock = (seconds: number) => {
  const whole = Math.round(seconds);
  return `${String(Math.floor(whole / 60)).padStart(2, '0')}:${String(whole % 60).padStart(2, '0')}`;
};

export interface ScrubberProps {
  p: number;
  index: number;
  playing: boolean;
  onTogglePlay: () => void;
  onSeek: (globalP: number, smooth: boolean) => void;
  className?: string;
}

/**
 * Linha do tempo de vídeo, em pé: o play em cima e a trilha descendo como a própria rolagem da página.
 * Arrastar a cabeça de leitura rola a página até o ponto escolhido.
 */
export const Scrubber: React.FC<ScrubberProps> = ({ p, index, playing, onTogglePlay, onSeek, className }) => {
  const trackRef = useRef<HTMLDivElement>(null);
  const dragging = useRef(false);

  const fractionAt = (clientY: number) => {
    const rect = trackRef.current?.getBoundingClientRect();
    return rect ? clamp01((clientY - rect.top) / rect.height) : 0;
  };

  const onKeyDown = (event: React.KeyboardEvent) => {
    const step = 5 / TOTAL_SECONDS;
    const keys: Record<string, number> = {
      ArrowDown: p + step,
      ArrowRight: p + step,
      ArrowUp: p - step,
      ArrowLeft: p - step,
      Home: 0,
      End: 1,
    };
    if (event.key in keys) {
      event.preventDefault();
      onSeek(clamp01(keys[event.key]), false);
    }
  };

  return (
    <div className={cn('flex min-h-0 flex-col items-center gap-3', className)}>
      <button
        type="button"
        onClick={onTogglePlay}
        aria-label={playing ? 'Pausar a demonstração' : 'Reproduzir a demonstração'}
        title={playing ? 'Pausar' : 'Reproduzir'}
        className="grid size-10 shrink-0 place-items-center rounded-full border border-action-deep bg-action text-action-foreground shadow-action transition-transform duration-fast hover:-translate-y-0.5 active:translate-y-0.5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      >
        {playing ? <Pause className="size-4" /> : <Play className="ml-0.5 size-4" />}
      </button>

      <div
        ref={trackRef}
        role="slider"
        tabIndex={0}
        aria-label="Linha do tempo da demonstração"
        aria-orientation="vertical"
        aria-valuemin={0}
        aria-valuemax={TOTAL_SECONDS}
        aria-valuenow={Math.round(p * TOTAL_SECONDS)}
        aria-valuetext={`${clock(p * TOTAL_SECONDS)}, ${CHAPTERS[index].title}`}
        onKeyDown={onKeyDown}
        onPointerDown={(event) => {
          dragging.current = true;
          event.currentTarget.setPointerCapture(event.pointerId);
          onSeek(fractionAt(event.clientY), false);
        }}
        onPointerMove={(event) => dragging.current && onSeek(fractionAt(event.clientY), false)}
        onPointerUp={() => (dragging.current = false)}
        onPointerCancel={() => (dragging.current = false)}
        className="group relative flex min-h-24 w-7 flex-1 cursor-pointer touch-none justify-center rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
      >
        <span className="absolute inset-y-0 w-1.5 overflow-hidden rounded-full bg-border">
          <span className="absolute inset-x-0 top-0 bg-primary" style={{ height: `${p * 100}%` }} />
        </span>
        {CHAPTER_STARTS.slice(1).map((start) => (
          <span key={start} aria-hidden className="absolute h-[3px] w-3 -translate-y-1/2 rounded-full bg-card" style={{ top: `${start * 100}%` }} />
        ))}
        <span
          aria-hidden
          className="absolute size-4 -translate-y-1/2 rounded-full border-2 border-card bg-action shadow-action transition-transform duration-fast group-hover:scale-110"
          style={{ top: `${p * 100}%` }}
        />
      </div>

      <span className="shrink-0 text-center font-mono text-[10px] font-semibold leading-tight tabular-nums text-muted-foreground">
        {clock(p * TOTAL_SECONDS)}
        <span className="block opacity-60">{clock(TOTAL_SECONDS)}</span>
      </span>
    </div>
  );
};
