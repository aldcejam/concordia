import React, { useLayoutEffect, useRef, useState } from 'react';
import { cn } from '@/utils/cn';
import { clamp01, easeInOut, lerp, segment } from '@/landing/lib/motion';
import { useScrollProgress } from '@/landing/lib/scrollProgress';
import { APPS, FROZEN, type FrozenId, type HotId } from './data';

type Row =
  | { kind: 'frozen'; id: FrozenId; left: string; right: string }
  | { kind: 'hot'; id: HotId; left: string; right: string };

/** O código de cada aplicação antes da extração, na ordem em que as partes se misturavam. */
const ROWS: Row[] = [
  {
    kind: 'hot',
    id: 'importacao',
    left: 'Importar planilha SINAPI',
    right: 'Importar backlog em JSON',
  },
  { kind: 'frozen', id: 'hierarquia', left: 'Árvore da EAP', right: 'Árvore de épicos e itens' },
  { kind: 'hot', id: 'recurso', left: 'Serviço com preço e BDI', right: 'Item com story points' },
  {
    kind: 'frozen',
    id: 'precedencias',
    left: 'Amarração entre etapas',
    right: 'Dependência entre itens',
  },
  {
    kind: 'frozen',
    id: 'medicao',
    left: 'Medição e prazo da etapa',
    right: 'Apontamento e prazo da sprint',
  },
  {
    kind: 'hot',
    id: 'progresso',
    left: 'Avanço por % e peso em R$',
    right: 'Avanço por horas e aceite',
  },
  {
    kind: 'frozen',
    id: 'independentes',
    left: 'Etapas livres para adiantar',
    right: 'Itens livres para puxar',
  },
  {
    kind: 'hot',
    id: 'recomendacao',
    left: 'Sugestão por IA',
    right: 'Valor por ponto na velocity',
  },
  {
    kind: 'frozen',
    id: 'sugestoes',
    left: 'Adiantar a etapa na trilha',
    right: 'Reordenar a sprint',
  },
];

const STEPS = [
  'O Concordia nasceu para obras. O DevFlow, para sprints. Escritos separados, cada um teria o seu cronograma inteiro.',
  'Cinco dessas partes fazem a mesma coisa com outro nome.',
  'Essa parte comum vira o núcleo do framework: escrita uma vez e fechada para mudanças.',
  'O que sobra é o que muda de um domínio para outro. Cada aplicação encaixa ali as suas regras.',
];

const HEAD = 30;

function useWidth(ref: React.RefObject<HTMLElement>) {
  const [width, setWidth] = useState(0);
  useLayoutEffect(() => {
    const element = ref.current;
    if (!element) return;
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(element);
    setWidth(element.getBoundingClientRect().width);
    return () => observer.disconnect();
  }, [ref]);
  return width;
}

function geometry(width: number) {
  const compact = width < 560;
  const pitch = compact ? 44 : 52;
  const blockH = compact ? 36 : 42;
  const colW = compact ? width * 0.485 : Math.min(270, width * 0.3);
  const coreW = compact ? width * 0.9 : Math.min(300, width * 0.36);
  const coreX = (width - coreW) / 2;
  const coreTop = compact ? 0.9 : 1.6;
  const hotTop = compact ? 6.6 : 2.1;
  const height = HEAD + (compact ? (hotTop + 4) * pitch : 9 * pitch);
  return { compact, pitch, blockH, colW, coreW, coreX, coreTop, hotTop, height };
}

const LEFT_TONE = APPS[0].tone;
const RIGHT_TONE = APPS[1].tone;

export const ProblemSection: React.FC = () => {
  const sectionRef = useRef<HTMLElement>(null);
  const stageRef = useRef<HTMLDivElement>(null);
  const p = useScrollProgress(sectionRef);
  const width = useWidth(stageRef);
  const stageW = width || 600;
  const g = geometry(stageW);

  const highlight = segment(p, 0.1, 0.3);
  const travel = easeInOut(segment(p, 0.38, 0.66));
  const merge = segment(p, 0.64, 0.74);
  const sockets = segment(p, 0.8, 0.9);
  const step = p < 0.1 ? 0 : p < 0.38 ? 1 : p < 0.76 ? 2 : 3;

  const rowY = (row: number) => HEAD + row * g.pitch;
  let frozenIndex = 0;
  let hotIndex = 0;

  const blocks = ROWS.flatMap((row, index) => {
    const start = rowY(index);
    const finalRow = row.kind === 'frozen' ? g.coreTop + frozenIndex++ : g.hotTop + hotIndex++;
    const end = rowY(finalRow);
    const y = lerp(start, end, travel);
    return (['left', 'right'] as const).map((side) => {
      const fromX = side === 'left' ? 0 : stageW - g.colW;
      const toX = row.kind === 'frozen' ? g.coreX : fromX;
      const x = lerp(fromX, toX, travel);
      const w = row.kind === 'frozen' ? lerp(g.colW, g.coreW, travel) : g.colW;
      const opacity = row.kind === 'frozen' ? 1 - merge : 1 - highlight * 0.45 + sockets * 0.45;
      // O texto some antes do encontro, para os dois nomes não se sobreporem no centro.
      const text = row.kind === 'frozen' ? 1 - segment(travel, 0.45, 0.8) : 1;
      // E o fundo escurece até a cor do núcleo, onde os dois blocos viram um só.
      const dark = row.kind === 'frozen' ? segment(travel, 0.5, 1) : 0;
      return { key: `${row.id}-${side}`, row, side, x, y, w, opacity, text, dark };
    });
  });

  const coreRows = FROZEN.map((spot, index) => ({ spot, y: rowY(g.coreTop + index) }));
  const corePanel = easeInOut(segment(p, 0.5, 0.7));
  const coreTopY = rowY(g.coreTop) - (g.compact ? 34 : 40);
  const coreBottomY = rowY(g.coreTop + 4) + g.blockH + 12;

  return (
    <section
      ref={sectionRef}
      id="problema"
      aria-labelledby="problema-titulo"
      className="relative bg-background blueprint-grid"
      style={{ height: '320vh' }}
    >
      <div className="sticky top-16 flex h-[calc(100svh-4rem)] items-center">
        <div className="mx-auto grid w-full max-w-[1500px] items-center gap-6 px-4 sm:px-6 lg:grid-cols-[minmax(0,0.8fr)_minmax(0,1.2fr)] lg:gap-12 lg:px-8">
          <div className="max-w-[560px]">
            <h1
              id="problema-titulo"
              className="text-[2rem] font-extrabold leading-[1.04] tracking-[-0.035em] text-foreground sm:text-5xl lg:text-[3.6rem]"
            >
              Uma obra e uma sprint têm o mesmo cronograma por baixo.
            </h1>
            <ol className="mt-5 space-y-3 lg:mt-8" aria-live="polite">
              {STEPS.map((text, index) => (
                <li
                  key={text}
                  className={cn(
                    'border-l-[3px] pl-4 text-base leading-relaxed transition-all duration-standard sm:text-lg',
                    index === step
                      ? 'border-action text-foreground'
                      : 'border-border text-foreground/45',
                    index !== step && 'hidden lg:block',
                  )}
                >
                  {text}
                </li>
              ))}
            </ol>
          </div>

          <div ref={stageRef} className="relative w-full" style={{ height: g.height }} aria-hidden>
            {width > 0 && (
              <>
                <ColumnHead
                  x={0}
                  w={g.colW}
                  tone={LEFT_TONE}
                  label={sockets > 0.5 && !g.compact ? `Encaixes do ${APPS[0].name}` : APPS[0].name}
                />
                <ColumnHead
                  x={width - g.colW}
                  w={g.colW}
                  tone={RIGHT_TONE}
                  label={sockets > 0.5 && !g.compact ? `Encaixes do ${APPS[1].name}` : APPS[1].name}
                  align="right"
                />

                <svg
                  className="absolute inset-0 h-full w-full overflow-visible"
                  style={{ opacity: clamp01(1 - travel * 3) }}
                >
                  {ROWS.map((row, index) =>
                    row.kind === 'frozen' ? (
                      <line
                        key={row.id}
                        x1={g.colW}
                        x2={lerp(g.colW, width - g.colW, highlight)}
                        y1={rowY(index) + g.blockH / 2}
                        y2={rowY(index) + g.blockH / 2}
                        stroke="var(--action)"
                        strokeWidth={2}
                        strokeDasharray="5 6"
                        opacity={highlight}
                      />
                    ) : null,
                  )}
                </svg>

                <div
                  className="landing-dark-grid absolute rounded-2xl bg-primary-deep shadow-[0_18px_40px_-18px_rgba(0,0,0,0.55)]"
                  style={{
                    left: g.coreX - 12,
                    width: g.coreW + 24,
                    top: coreTopY,
                    height: coreBottomY - coreTopY,
                    opacity: corePanel,
                    transform: `scale(${lerp(0.94, 1, corePanel)})`,
                  }}
                >
                  <p
                    className="px-4 pt-3 text-sm font-extrabold text-white"
                    style={{ opacity: merge }}
                  >
                    Núcleo Chronos
                  </p>
                </div>

                {coreRows.map(({ spot, y }) => (
                  <div
                    key={spot.id}
                    className="absolute flex items-center rounded-lg bg-white/10 px-3 text-sm font-bold text-white ring-1 ring-inset ring-white/15"
                    style={{
                      left: g.coreX,
                      top: y,
                      width: g.coreW,
                      height: g.blockH,
                      opacity: merge,
                    }}
                  >
                    {spot.title}
                  </div>
                ))}

                {blocks.map((block) => {
                  const isHot = block.row.kind === 'hot';
                  const lit = !isHot && highlight > 0;
                  return (
                    <div
                      key={block.key}
                      className={cn(
                        block.side === 'left' ? LEFT_TONE : RIGHT_TONE,
                        'absolute flex items-center overflow-hidden rounded-lg border font-bold text-foreground',
                        g.compact
                          ? 'px-2 text-[12px] leading-[1.15]'
                          : 'px-3 text-sm leading-tight',
                        isHot && sockets > 0.5
                          ? 'border-dashed border-[var(--app)] bg-[var(--app-soft)]'
                          : 'border-border bg-card',
                      )}
                      style={{
                        left: block.x,
                        top: block.y,
                        width: block.w,
                        height: g.blockH,
                        opacity: block.opacity,
                        ...(block.dark > 0 && {
                          background: `color-mix(in oklab, var(--primary-deep) ${Math.round(block.dark * 100)}%, var(--card))`,
                          borderColor: 'transparent',
                        }),
                        boxShadow: lit
                          ? `inset 4px 0 0 var(--app), 0 0 0 ${2 * highlight}px color-mix(in oklab, var(--action) ${Math.round(highlight * 55 * (1 - block.dark))}%, transparent)`
                          : 'inset 4px 0 0 var(--app)',
                      }}
                    >
                      <span
                        className={cn('pl-1', g.compact ? 'line-clamp-2' : 'truncate')}
                        style={{ opacity: block.text }}
                      >
                        {block.side === 'left' ? block.row.left : block.row.right}
                      </span>
                    </div>
                  );
                })}
              </>
            )}
          </div>
        </div>
      </div>
    </section>
  );
};

const ColumnHead: React.FC<{
  x: number;
  w: number;
  tone: string;
  label: string;
  align?: 'right';
}> = ({ x, w, tone, label, align }) => (
  <p
    className={cn(
      tone,
      'absolute top-0 flex items-center gap-2 text-sm font-extrabold text-[var(--app-deep)]',
      align === 'right' && 'justify-end',
    )}
    style={{ left: x, width: w, height: HEAD - 8 }}
  >
    <span className="size-2.5 rounded-full bg-[var(--app)]" />
    {label}
  </p>
);
