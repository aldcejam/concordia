import React from 'react';
import { cn } from '@/utils/cn';
import { CHAPTERS } from './chapters';

export interface ChapterCardProps {
  index: number;
  /** Posição vertical: 1 abaixo da tela, 0 cobrindo, -1 acima. */
  offset: number;
  /** Largura da tela simulada: o título acompanha o tamanho do aparelho. */
  screenWidth: number;
}

/** Cartela de abertura de capítulo: a tela do aparelho inteira em verde, com o título no centro. */
export const ChapterCard: React.FC<ChapterCardProps> = ({ index, offset, screenWidth }) => {
  const chapter = CHAPTERS[index];
  const titleSize = Math.round(Math.min(68, Math.max(32, screenWidth * 0.07)));

  return (
    <div
      aria-hidden
      className="landing-dark-grid absolute inset-0 flex flex-col items-center justify-center bg-primary-deep px-8 text-center text-white shadow-[0_0_48px_rgba(0,0,0,0.35)]"
      style={{ transform: `translateY(${offset * 100}%)` }}
    >
      <p className="font-mono text-sm font-semibold text-white/60">{chapter.uc}</p>
      <p className="mt-3 max-w-[14ch] text-balance font-extrabold leading-[1.05] tracking-tight" style={{ fontSize: titleSize }}>
        {chapter.title}
      </p>
      <ol className="mt-8 flex items-center gap-2">
        {CHAPTERS.map((item, i) => (
          <li
            key={item.id}
            className={cn('h-1.5 rounded-full', i === index ? 'w-8 bg-action' : i < index ? 'w-4 bg-white/60' : 'w-4 bg-white/20')}
          />
        ))}
      </ol>
    </div>
  );
};
