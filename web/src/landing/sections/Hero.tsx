import React from 'react';
import { Play } from 'lucide-react';
import { TactileButton } from '@/components/atoms/TactileButton/TactileButton';
import { TactileNode } from '@/components/atoms/TactileNode/TactileNode';
import type { NodeStatus } from '@/types/timeline';
import { cn } from '@/utils/cn';
import { DeviceSelector } from '../device/DeviceSelector';
import { DEVICES } from '../device/devices';
import { useDevice } from '../device/DeviceContext';
import { APP_URL, scrollToChapter } from './links';

interface SculptureNode {
  status: NodeStatus;
  progress?: number;
  code: string;
  name: string;
  note: string;
  x: number;
  y: number;
  /** Capítulo da demonstração que mostra este momento. */
  chapter: number;
}

const NODES: SculptureNode[] = [
  { status: 'completed', code: '4.1.1', name: 'Escavação de vala', note: 'Concluída', x: 24, y: 7, chapter: 2 },
  { status: 'in_progress', progress: 65, code: '4.1.2', name: 'Tubo PVC DN 150', note: '65% medido', x: 64, y: 23, chapter: 2 },
  { status: 'delayed', code: '4.1.3', name: 'Boca de lobo', note: '7 dias de atraso', x: 30, y: 40, chapter: 3 },
  { status: 'accelerate', code: '6.1.1', name: 'Chapisco dos arrimos', note: 'Dá para adiantar', x: 68, y: 57, chapter: 4 },
  { status: 'locked', code: '4.1.4', name: 'Reaterro de vala', note: 'Aguarda 4.1.2', x: 33, y: 74, chapter: 1 },
  { status: 'planned', code: '9.1.1', name: 'Preparo de solo', note: 'Orçada', x: 64, y: 91, chapter: 0 },
];

const VIEW_W = 400;
const VIEW_H = 560;

function trailPath(nodes: SculptureNode[]): string {
  const points = nodes.map((node) => ({ x: (node.x / 100) * VIEW_W, y: (node.y / 100) * VIEW_H }));
  return points.reduce((path, point, index) => {
    if (index === 0) return `M ${point.x} ${point.y}`;
    const previous = points[index - 1];
    const middle = (previous.y + point.y) / 2;
    return `${path} C ${previous.x} ${middle}, ${point.x} ${middle}, ${point.x} ${point.y}`;
  }, '');
}

const PATH = trailPath(NODES);
/** Trecho já percorrido: da etapa concluída até a que está em execução. */
const DONE_PATH = trailPath(NODES.slice(0, 2));

/** A trilha do hero: átomos TactileNode reais sobre o caminho pontilhado; cada nó leva ao capítulo correspondente. */
const TrailSculpture: React.FC = () => (
  <div className="relative mx-auto h-[500px] w-full max-w-[520px] sm:h-[580px]">
    <svg className="pointer-events-none absolute inset-0 h-full w-full" viewBox={`0 0 ${VIEW_W} ${VIEW_H}`} preserveAspectRatio="none" aria-hidden>
      <path d={PATH} fill="none" stroke="var(--border)" strokeWidth="7" strokeLinecap="round" strokeDasharray="2 16" vectorEffect="non-scaling-stroke" />
      <path
        d={DONE_PATH}
        fill="none"
        stroke="var(--primary)"
        strokeWidth="7"
        strokeLinecap="round"
        pathLength={100}
        className="landing-draw"
        style={{ strokeDasharray: '100 200', '--draw-length': 100 } as React.CSSProperties}
      />
    </svg>

    {NODES.map((node, index) => {
      const labelRight = node.x < 50;
      return (
        <div key={node.code} className="absolute" style={{ left: `${node.x}%`, top: `${node.y}%` }}>
          {/* O deslocamento fica no invólucro: as animações de entrada usam `transform` e o apagariam. */}
          <span className="absolute -translate-x-1/2 -translate-y-1/2">
            <button
              type="button"
              onClick={() => scrollToChapter(node.chapter)}
              aria-label={`${node.code} ${node.name}: ${node.note}. Ver na demonstração`}
              className="landing-pop relative block rounded-full focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-ring focus-visible:ring-offset-4"
              style={{ animationDelay: `${0.35 + index * 0.14}s` }}
            >
              <TactileNode status={node.status} progress={node.progress} isPulsing={node.status === 'in_progress'} />
              {node.status === 'accelerate' && (
                <span className="gold-float absolute -top-8 left-1/2 -ml-[46px] w-[92px] rounded-full bg-gold py-1 text-center text-[10px] font-extrabold text-foreground shadow-gold">
                  ⚡ ADIANTAR!
                </span>
              )}
            </button>
          </span>
          <span className={cn('absolute top-0 -translate-y-1/2', labelRight ? 'left-12' : 'right-12')} aria-hidden>
            <span
              className={cn(
                'landing-rise block w-max max-w-[150px] rounded-xl border border-border bg-card px-3 py-2 shadow-sm sm:max-w-[200px]',
                !labelRight && 'text-right',
              )}
              style={{ animationDelay: `${0.5 + index * 0.14}s` }}
            >
              <span className="block font-mono text-[11px] font-semibold text-primary">{node.code}</span>
              <span className="block text-sm font-extrabold leading-tight text-foreground">{node.name}</span>
              <span className="block text-xs text-muted-foreground">{node.note}</span>
            </span>
          </span>
        </div>
      );
    })}
  </div>
);

export const Hero: React.FC = () => {
  const { device } = useDevice();

  return (
    <section id="inicio" className="relative overflow-hidden bg-background blueprint-grid">
      <div className="mx-auto grid max-w-[1500px] items-center gap-10 px-4 pb-16 pt-12 sm:px-6 lg:grid-cols-[minmax(0,1.05fr)_minmax(0,0.95fr)] lg:gap-6 lg:px-8 lg:pb-24 lg:pt-20">
        <div className="max-w-[640px]">
          <h1 className="text-[2.6rem] font-extrabold leading-[1.02] tracking-[-0.035em] text-foreground sm:text-6xl lg:text-[4.25rem]">
            O orçamento da obra vira uma trilha que a equipe inteira entende.
          </h1>
          <p className="mt-6 max-w-[56ch] text-lg leading-relaxed text-foreground/75">
            O Concordia lê a planilha orçamentária, monta a EAP com pesos e transforma cada serviço num ponto da trilha. Quando algo atrasa, ele cruza
            as dependências e sugere o que dá para adiantar.
          </p>

          <div className="mt-9 flex flex-wrap items-center gap-x-6 gap-y-4">
            <TactileButton variant="action" size="lg" className="h-12 px-6" onClick={() => scrollToChapter(0)} leftIcon={<Play className="size-4" />}>
              Ver funcionando no {DEVICES[device].label.toLowerCase()}
            </TactileButton>
            <a
              href={APP_URL}
              className="rounded-md text-base font-bold text-primary underline decoration-2 underline-offset-4 hover:text-primary-deep focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
            >
              Abrir o sistema
            </a>
          </div>

          <div className="mt-10 border-t border-dashed border-border pt-6">
            <p className="mb-3 text-sm font-semibold text-muted-foreground">Escolha em que aparelho assistir:</p>
            <DeviceSelector size="lg" />
          </div>
        </div>

        <TrailSculpture />
      </div>
    </section>
  );
};
