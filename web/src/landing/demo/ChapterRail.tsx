import React from 'react';
import { TactileNode } from '@/components/atoms/TactileNode/TactileNode';
import { cn } from '@/utils/cn';
import { CHAPTERS } from './chapters';
import { activeStepIndex, CHAPTER_ENTRIES, toGlobal } from './timeline';

export interface ChapterRailProps {
  index: number;
  local: number;
  onSeek: (globalP: number) => void;
  className?: string;
}

/** Os capítulos como uma trilha do próprio Concordia: o anel do nó atual é o progresso do capítulo. */
export const ChapterRail: React.FC<ChapterRailProps> = ({ index, local, onSeek, className }) => {
  const chapter = CHAPTERS[index];
  const activeStep = activeStepIndex(chapter, local);

  return (
    <nav aria-label="Capítulos da demonstração" className={cn('min-h-0 flex-col overflow-y-auto py-2 pr-2', className)}>
      <p className="mb-6 max-w-[34ch] text-sm text-muted-foreground">
        Role a página para assistir. Toque num capítulo ou num passo para pular até ele.
      </p>
      <ol className="relative space-y-5">
        <span aria-hidden className="absolute bottom-6 left-6 top-6 border-l-2 border-dashed border-border" />
        {CHAPTERS.map((item, i) => {
          const current = i === index;
          const status = i < index ? 'completed' : current ? 'in_progress' : 'planned';
          return (
            <li key={item.id} className="relative">
              <button
                type="button"
                onClick={() => onSeek(CHAPTER_ENTRIES[i])}
                aria-current={current ? 'step' : undefined}
                className="group flex w-full items-center gap-4 rounded-2xl text-left focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-4"
              >
                <TactileNode status={status} size="sm" progress={current ? local * 100 : undefined} isPulsing={false} />
                <span className="min-w-0">
                  <span className="block font-mono text-[11px] font-semibold text-muted-foreground">{item.uc}</span>
                  <span
                    className={cn(
                      'block text-base font-extrabold leading-tight transition-colors duration-fast',
                      current ? 'text-foreground' : 'text-muted-foreground group-hover:text-foreground',
                    )}
                  >
                    {item.title}
                  </span>
                </span>
              </button>

              {current && (
                <div className="ml-16 mt-3 space-y-3">
                  <p className="text-sm leading-relaxed text-foreground/80">{chapter.summary}</p>
                  <ol className="space-y-1">
                    {chapter.steps.map((step, k) => {
                      const done = k < activeStep;
                      const active = k === activeStep;
                      return (
                        <li key={step.title}>
                          <button
                            type="button"
                            onClick={() => onSeek(toGlobal(index, step.at + 0.002))}
                            className={cn(
                              'flex w-full items-start gap-3 rounded-xl px-2 py-1.5 text-left transition-colors duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                              active ? 'bg-card shadow-sm' : 'hover:bg-card/60',
                            )}
                          >
                            <span
                              aria-hidden
                              className={cn(
                                'mt-1.5 size-2.5 shrink-0 rounded-full border-2',
                                done && 'border-primary bg-primary',
                                active && 'border-action bg-action',
                                !done && !active && 'border-border bg-card',
                              )}
                            />
                            <span className="min-w-0">
                              <span className={cn('block text-sm font-bold', active || done ? 'text-foreground' : 'text-muted-foreground')}>{step.title}</span>
                              {active && <span className="mt-0.5 block text-sm leading-snug text-muted-foreground">{step.text}</span>}
                            </span>
                          </button>
                        </li>
                      );
                    })}
                  </ol>
                </div>
              )}
            </li>
          );
        })}
      </ol>
    </nav>
  );
};
