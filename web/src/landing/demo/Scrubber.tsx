import React, { useRef } from 'react';
import { Pause, Play } from 'lucide-react';
import { cn } from '@/utils/cn';
import { clamp01 } from '../lib/motion';
import { CHAPTERS } from './chapters';
import { CHAPTER_SPANS, CHAPTER_STARTS, TOTAL_SECONDS } from './timeline';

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

/** Linha do tempo de vídeo: arrastar a cabeça de leitura rola a página até o ponto escolhido. */
export const Scrubber: React.FC<ScrubberProps> = ({ p, index, playing, onTogglePlay, onSeek, className }) => {
  const trackRef = useRef<HTMLDivElement>(null);
  const dragging = useRef(false);

  const fractionAt = (clientX: number) => {
    const rect = trackRef.current?.getBoundingClientRect();
    return rect ? clamp01((clientX - rect.left) / rect.width) : 0;
  };

  const onKeyDown = (event: React.KeyboardEvent) => {
    const step = 5 / TOTAL_SECONDS;
    const keys: Record<string, number> = { ArrowRight: p + step, ArrowLeft: p - step, Home: 0, End: 1 };
    if (event.key in keys) {
      event.preventDefault();
      onSeek(clamp01(keys[event.key]), false);
    }
  };

  return (
    <div className={cn('flex items-center gap-3 rounded-2xl border border-border bg-card/95 px-3 py-2 shadow-sm backdrop-blur sm:gap-4 sm:px-4', className)}>
      <button
        type="button"
        onClick={onTogglePlay}
        aria-label={playing ? 'Pausar a demonstração' : 'Reproduzir a demonstração'}
        className="grid size-10 shrink-0 place-items-center rounded-full border border-action-deep bg-action text-action-foreground shadow-action transition-transform duration-fast hover:-translate-y-0.5 active:translate-y-0.5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      >
        {playing ? <Pause className="size-4" /> : <Play className="ml-0.5 size-4" />}
      </button>

      <div className="min-w-0 flex-1">
        <div
          ref={trackRef}
          role="slider"
          tabIndex={0}
          aria-label="Linha do tempo da demonstração"
          aria-valuemin={0}
          aria-valuemax={TOTAL_SECONDS}
          aria-valuenow={Math.round(p * TOTAL_SECONDS)}
          aria-valuetext={`${clock(p * TOTAL_SECONDS)}, ${CHAPTERS[index].title}`}
          onKeyDown={onKeyDown}
          onPointerDown={(event) => {
            dragging.current = true;
            event.currentTarget.setPointerCapture(event.pointerId);
            onSeek(fractionAt(event.clientX), false);
          }}
          onPointerMove={(event) => dragging.current && onSeek(fractionAt(event.clientX), false)}
          onPointerUp={() => (dragging.current = false)}
          onPointerCancel={() => (dragging.current = false)}
          className="group relative flex h-7 cursor-pointer touch-none items-center rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          <span className="absolute inset-x-0 h-1.5 overflow-hidden rounded-full bg-border">
            <span className="absolute inset-y-0 left-0 bg-primary" style={{ width: `${p * 100}%` }} />
          </span>
          {CHAPTER_STARTS.slice(1).map((start) => (
            <span key={start} aria-hidden className="absolute h-3 w-[3px] -translate-x-1/2 rounded-full bg-card" style={{ left: `${start * 100}%` }} />
          ))}
          <span
            aria-hidden
            className="absolute size-4 -translate-x-1/2 rounded-full border-2 border-card bg-action shadow-action transition-transform duration-fast group-hover:scale-110"
            style={{ left: `${p * 100}%` }}
          />
        </div>
        <div className="relative mt-0.5 hidden h-4 md:block" aria-hidden>
          {CHAPTERS.map((chapter, i) => (
            <span
              key={chapter.id}
              className={cn('absolute truncate pl-1 text-[11px] font-bold', i === index ? 'text-foreground' : 'text-muted-foreground')}
              style={{ left: `${CHAPTER_STARTS[i] * 100}%`, width: `${CHAPTER_SPANS[i] * 100}%` }}
            >
              {chapter.title}
            </span>
          ))}
        </div>
      </div>

      <span className="shrink-0 font-mono text-xs font-semibold tabular-nums text-muted-foreground">
        {clock(p * TOTAL_SECONDS)} <span className="opacity-60">/ {clock(TOTAL_SECONDS)}</span>
      </span>
    </div>
  );
};
