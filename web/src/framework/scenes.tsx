import React from 'react';
import { Check, X } from 'lucide-react';
import { TactileNode } from '@/components/atoms/TactileNode/TactileNode';
import type { NodeStatus } from '@/types/timeline';
import { cn } from '@/utils/cn';
import { easeInOut, lerp, segment } from '@/landing/lib/motion';
import type { AppInstance, SceneNode } from './data';

/**
 * Cenas dos pontos fixos. Cada cena é uma função pura do tempo `t` (0 a 1) e da aplicação ligada na chave:
 * a lógica é a mesma, só os nomes mudam.
 */
export interface SceneProps {
  t: number;
  app: AppInstance;
}

const pct = (value: number) => `${value.toLocaleString('pt-BR', { maximumFractionDigits: 0 })}%`;

const Bar: React.FC<{
  value: number;
  tone?: 'primary' | 'app' | 'warning';
  className?: string;
}> = ({ value, tone = 'primary', className }) => (
  <span className={cn('relative block h-2 overflow-hidden rounded-full bg-muted', className)}>
    <span
      className={cn(
        'absolute inset-y-0 left-0 rounded-full',
        tone === 'primary' && 'bg-primary',
        tone === 'app' && 'bg-[var(--app)]',
        tone === 'warning' && 'bg-warning',
      )}
      style={{ width: `${Math.max(0, Math.min(100, value))}%` }}
    />
  </span>
);

const Code: React.FC<{ children: React.ReactNode; className?: string }> = ({
  children,
  className,
}) => (
  <span className={cn('font-mono text-[11px] font-semibold text-[var(--app-deep)]', className)}>
    {children}
  </span>
);

/* ── Árvore e consolidação ─────────────────────────────────────────────── */

export const HierarchyScene: React.FC<SceneProps> = ({ t, app }) => {
  let order = 0;
  const groups = app.tree.groups.map((group) => {
    const leaves = group.leaves.map((leaf) => {
      const start = 0.06 + order++ * 0.17;
      return { ...leaf, value: leaf.target * easeInOut(segment(t, start, start + 0.3)) };
    });
    const weight = leaves.reduce((sum, leaf) => sum + leaf.weight, 0);
    const value = leaves.reduce((sum, leaf) => sum + leaf.weight * leaf.value, 0) / weight;
    return { name: group.name, leaves, weight, value };
  });
  const total = groups.reduce((sum, group) => sum + group.weight, 0);
  const root = groups.reduce((sum, group) => sum + group.weight * group.value, 0) / total;

  return (
    <div className="space-y-3">
      <TreeRow depth={0} label={app.tree.root} value={root} strong />
      {groups.map((group) => (
        <div key={group.name} className="space-y-2">
          <TreeRow depth={1} label={group.name} value={group.value} />
          {group.leaves.map((leaf) => (
            <TreeRow
              key={leaf.code}
              depth={2}
              code={leaf.code}
              label={leaf.name}
              value={leaf.value}
              weight={`peso ${pct((leaf.weight / total) * 100)}`}
              tone="app"
            />
          ))}
        </div>
      ))}
      <p className="pt-2 text-sm text-muted-foreground">
        O núcleo soma de baixo para cima. O peso de cada {app.words.atividade} vem do hot spot de
        avanço do {app.name}: {app.words.weightBasis}.
      </p>
    </div>
  );
};

const TreeRow: React.FC<{
  depth: number;
  label: string;
  value: number;
  code?: string;
  weight?: string;
  strong?: boolean;
  tone?: 'app';
}> = ({ depth, label, value, code, weight, strong, tone }) => (
  <div
    className="grid grid-cols-[minmax(0,1fr)_minmax(64px,0.6fr)_44px] items-center gap-3"
    style={{ paddingLeft: depth * 18 }}
  >
    <span
      className={cn(
        'min-w-0 truncate text-sm',
        strong
          ? 'font-extrabold text-foreground'
          : depth === 1
            ? 'font-bold text-foreground'
            : 'text-foreground/85',
      )}
    >
      {code && <Code className="mr-1.5">{code}</Code>}
      {label}
      {weight && <span className="ml-2 text-xs text-muted-foreground">{weight}</span>}
    </span>
    <Bar value={value} tone={tone ?? 'primary'} />
    <span className="text-right font-mono text-xs font-semibold tabular-nums text-foreground">
      {pct(value)}
    </span>
  </div>
);

/* ── Dependências ──────────────────────────────────────────────────────── */

export const PrecedenceScene: React.FC<SceneProps> = ({ t, app }) => {
  const { a, fi, ii } = app.precedence;
  const progress =
    t < 0.12
      ? 0
      : t < 0.55
        ? 40 * easeInOut(segment(t, 0.12, 0.36))
        : 40 + 60 * easeInOut(segment(t, 0.55, 0.8));
  const iiOpen = progress > 0;
  const fiOpen = progress >= 100;
  const aStatus: NodeStatus =
    progress === 0 ? 'planned' : progress < 100 ? 'in_progress' : 'completed';

  return (
    <div>
      <div
        className="relative grid grid-cols-[1fr_1.2fr_1fr] items-center gap-2"
        style={{ minHeight: 230 }}
      >
        <svg
          className="pointer-events-none absolute inset-0 h-full w-full"
          viewBox="0 0 300 230"
          preserveAspectRatio="none"
          aria-hidden
        >
          <path
            d="M 70 84 C 150 84, 150 24, 230 24"
            fill="none"
            stroke={fiOpen ? 'var(--primary)' : 'var(--border)'}
            strokeWidth="3"
            vectorEffect="non-scaling-stroke"
            strokeDasharray={fiOpen ? undefined : '4 6'}
          />
          <path
            d="M 70 84 C 150 84, 150 144, 230 144"
            fill="none"
            stroke={iiOpen ? 'var(--primary)' : 'var(--border)'}
            strokeWidth="3"
            vectorEffect="non-scaling-stroke"
            strokeDasharray={iiOpen ? undefined : '4 6'}
          />
        </svg>
        <SceneNodeView node={a} status={aStatus} progress={progress} note={pct(progress)} />
        <div className="relative flex h-full flex-col justify-around pb-14 text-center">
          <Rule label="FI" text="espera terminar" open={fiOpen} />
          <Rule label="II" text="espera começar" open={iiOpen} />
        </div>
        <div className="relative flex h-full flex-col justify-between">
          <SceneNodeView
            node={fi}
            status={fiOpen ? 'planned' : 'locked'}
            note={fiOpen ? 'Liberada' : 'Bloqueada'}
          />
          <SceneNodeView
            node={ii}
            status={iiOpen ? 'planned' : 'locked'}
            note={iiOpen ? 'Liberada' : 'Bloqueada'}
          />
        </div>
      </div>
      <ul className="mt-4 space-y-1.5 text-sm">
        <LogLine show={iiOpen}>
          <Code>{a.code}</Code> começou: o II libera <Code>{ii.code}</Code>.
        </LogLine>
        <LogLine show={fiOpen}>
          <Code>{a.code}</Code> terminou: o FI libera <Code>{fi.code}</Code>.
        </LogLine>
      </ul>
      <p className="mt-3 text-sm text-muted-foreground">
        O FF nunca segura o início, só o término da sucessora.
      </p>
    </div>
  );
};

const Rule: React.FC<{ label: string; text: string; open: boolean }> = ({ label, text, open }) => (
  <span
    className={cn(
      'mx-auto inline-flex items-center gap-1.5 rounded-full border bg-card px-2.5 py-1 text-xs font-bold transition-colors duration-standard',
      open ? 'border-primary text-primary' : 'border-border text-muted-foreground',
    )}
  >
    <span className="font-mono">{label}</span>
    <span className="hidden font-semibold sm:inline">{text}</span>
  </span>
);

const SceneNodeView: React.FC<{
  node: SceneNode;
  status: NodeStatus;
  progress?: number;
  note: string;
  faded?: boolean;
}> = ({ node, status, progress, note, faded }) => (
  <div
    className={cn(
      'flex flex-col items-center gap-1.5 text-center transition-opacity duration-standard',
      faded && 'opacity-40',
    )}
  >
    <span key={status} className="landing-pop">
      <TactileNode status={status} size="sm" progress={progress} />
    </span>
    <Code>{node.code}</Code>
    <span className="max-w-[12ch] text-xs font-bold leading-tight text-foreground">
      {node.name}
    </span>
    <span className="text-[11px] text-muted-foreground">{note}</span>
  </div>
);

const LogLine: React.FC<{ show: boolean; children: React.ReactNode }> = ({ show, children }) =>
  show ? (
    <li className="landing-rise flex items-center gap-2 text-foreground/85">
      <Check className="size-4 shrink-0 text-primary" aria-hidden />
      <span>{children}</span>
    </li>
  ) : null;

/* ── Medição e prazos ──────────────────────────────────────────────────── */

const PIPELINE = [
  { label: 'Validar', hot: true },
  { label: 'Calcular %', hot: true },
  { label: 'Propagar na árvore', hot: false },
  { label: 'Conferir prazo', hot: false },
];

const MEASURE_AT = [0.08, 0.38, 0.68];
const DAYS = 10;

export const MeasureScene: React.FC<SceneProps> = ({ t, app }) => {
  const { item, deadlineDay, entries } = app.measure;
  const arrived = entries.filter((_, index) => t >= MEASURE_AT[index]);
  const last = arrived.length - 1;
  const local = last < 0 ? 0 : segment(t, MEASURE_AT[last], MEASURE_AT[last] + 0.26);
  const activeStep = last < 0 || local >= 1 ? -1 : Math.min(3, Math.floor(local * 4));
  const committed = arrived.filter((_, index) => index < last || local >= 0.75);
  const current = committed.at(-1);
  const late = current !== undefined && current.day > deadlineDay && current.percent < 100;
  const status: NodeStatus = late ? 'delayed' : current ? 'in_progress' : 'planned';

  return (
    <div>
      <div className="flex items-center gap-4">
        <span key={status} className="landing-pop">
          <TactileNode status={status} size="sm" progress={current?.percent} />
        </span>
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-bold text-foreground">
            <Code className="mr-1.5">{item.code}</Code>
            {item.name}
          </p>
          <Bar value={current?.percent ?? 0} tone={late ? 'warning' : 'primary'} className="mt-2" />
          <p
            className={cn(
              'mt-1.5 text-xs font-semibold',
              late ? 'text-warning' : 'text-muted-foreground',
            )}
          >
            {late
              ? `${current.day - deadlineDay} dia de atraso`
              : current
                ? `${pct(current.percent)} medido`
                : 'Sem medição'}
          </p>
        </div>
      </div>

      <div className="relative mt-7 h-14" aria-hidden>
        <span className="absolute inset-x-0 top-6 h-px bg-border" />
        <span
          className="absolute top-1 flex -translate-x-1/2 flex-col items-center"
          style={{ left: `${(deadlineDay / DAYS) * 100}%` }}
        >
          <span className="text-[11px] font-bold text-warning">Prazo</span>
          <span className="mt-0.5 h-6 w-px bg-warning" />
        </span>
        {entries.map((entry, index) => (
          <span
            key={entry.day}
            className={cn(
              'absolute top-[19px] size-3 -translate-x-1/2 rounded-full border-2 border-card transition-opacity duration-standard',
              index <= last ? 'bg-[var(--app)] opacity-100' : 'opacity-0',
            )}
            style={{ left: `${(entry.day / DAYS) * 100}%` }}
          />
        ))}
        <span className="absolute bottom-0 left-0 font-mono text-[11px] text-muted-foreground">
          dia 0
        </span>
        <span className="absolute bottom-0 right-0 font-mono text-[11px] text-muted-foreground">
          dia {DAYS}
        </span>
      </div>

      <ol className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
        {PIPELINE.map((stage, index) => (
          <li
            key={stage.label}
            className={cn(
              'rounded-lg border px-2.5 py-2 text-xs font-bold transition-colors duration-fast',
              index === activeStep
                ? stage.hot
                  ? 'border-[var(--app)] bg-[var(--app)] text-white'
                  : 'border-primary-deep bg-primary-deep text-white'
                : 'border-border bg-card text-foreground/70',
            )}
          >
            <span className="block text-[10px] font-semibold opacity-75">
              {stage.hot ? `Hot spot do ${app.name}` : 'Núcleo'}
            </span>
            {stage.label}
          </li>
        ))}
      </ol>

      <ul className="mt-4 space-y-1 text-sm">
        {arrived.map((entry) => (
          <li key={entry.day} className="landing-rise flex items-baseline gap-2 text-foreground/85">
            <span className="w-12 shrink-0 font-mono text-xs text-muted-foreground">
              dia {entry.day}
            </span>
            <span>{entry.input}</span>
            <span className="text-muted-foreground">vira</span>
            <span className="font-bold">{pct(entry.percent)}</span>
          </li>
        ))}
      </ul>
    </div>
  );
};

/* ── Quem pode adiantar ────────────────────────────────────────────────── */

const FILTERS = [
  { label: 'Já começou', at: 0.18 },
  { label: 'Depende da atrasada', at: 0.42 },
  { label: 'Está bloqueada', at: 0.64 },
];

export const IndependenceScene: React.FC<SceneProps> = ({ t, app }) => {
  const { delayed, descendant, started, blocked, free } = app.independence;
  const candidates: { node: SceneNode; out: number | null; why?: string }[] = [
    { node: started, out: 0, why: 'já tem avanço' },
    { node: descendant, out: 1, why: `vem depois de ${delayed.code}` },
    { node: blocked, out: 2, why: `espera ${blocked.by}` },
    ...free.map((node) => ({ node, out: null })),
  ];
  const activeFilter = FILTERS.reduce(
    (current, filter, index) => (t >= filter.at ? index : current),
    -1,
  );
  const done = t >= 0.84;

  return (
    <div>
      <div className="flex items-center gap-3 rounded-xl border border-warning/40 bg-warning-soft px-3 py-2.5">
        <span key={String(t > 0.04)} className="landing-pop">
          <TactileNode status={t > 0.04 ? 'delayed' : 'planned'} size="sm" />
        </span>
        <p className="text-sm font-bold text-foreground">
          <Code className="mr-1.5">{delayed.code}</Code>
          {delayed.name} atrasou
        </p>
      </div>

      <ol className="mt-4 flex flex-wrap gap-2" aria-label="Filtros do núcleo">
        {FILTERS.map((filter, index) => (
          <li
            key={filter.label}
            className={cn(
              'rounded-full border px-2.5 py-1 text-xs font-bold transition-colors duration-fast',
              index === activeFilter && !done
                ? 'border-primary-deep bg-primary-deep text-white'
                : index <= activeFilter
                  ? 'border-border bg-muted text-foreground/70'
                  : 'border-dashed border-border text-muted-foreground',
            )}
          >
            {filter.label}?
          </li>
        ))}
      </ol>

      <ul className="mt-4 grid gap-2 sm:grid-cols-2">
        {candidates.map(({ node, out, why }) => {
          const removed = out !== null && activeFilter >= out;
          const picked = out === null && done;
          return (
            <li
              key={node.code}
              className={cn(
                'flex items-center gap-2.5 rounded-lg border px-3 py-2 transition-all duration-standard',
                removed
                  ? 'border-border bg-muted/60 opacity-50'
                  : picked
                    ? 'border-gold bg-gold-soft'
                    : 'border-border bg-card',
              )}
            >
              <span
                className={cn(
                  'grid size-6 shrink-0 place-items-center rounded-full text-[11px] font-black',
                  removed
                    ? 'bg-border text-muted-foreground'
                    : picked
                      ? 'bg-gold text-foreground'
                      : 'bg-muted text-foreground/60',
                )}
                aria-hidden
              >
                {removed ? <X className="size-3.5" /> : picked ? '⚡' : ''}
              </span>
              <span className="min-w-0 text-sm leading-tight">
                <Code className="mr-1.5">{node.code}</Code>
                <span
                  className={cn(
                    'font-bold text-foreground',
                    removed && 'line-through decoration-foreground/40',
                  )}
                >
                  {node.name}
                </span>
                {removed && why && (
                  <span className="block text-xs text-muted-foreground">{why}</span>
                )}
                {picked && (
                  <span className="block text-xs font-semibold text-foreground/70">
                    pode adiantar
                  </span>
                )}
              </span>
            </li>
          );
        })}
      </ul>
      <p className="mt-4 text-sm text-muted-foreground">
        O núcleo entrega as candidatas; quem decide a ordem é o hot spot de recomendação do{' '}
        {app.name}.
      </p>
    </div>
  );
};

/* ── Aplicar a sugestão ────────────────────────────────────────────────── */

const ROW_H = 40;

export const ApplyScene: React.FC<SceneProps> = ({ t, app }) => {
  const { trail, delayed, chosen, suggestions } = app.apply;
  const before = trail.map((node) => node.code);
  const after = before.filter((code) => code !== chosen);
  after.splice(after.indexOf(delayed) + 1, 0, chosen);
  const move = easeInOut(segment(t, 0.5, 0.82));
  const selected = t >= 0.28;
  const pressed = t >= 0.42 && t < 0.5;
  const applied = t >= 0.5;

  return (
    <div className="grid gap-5 sm:grid-cols-[minmax(0,0.9fr)_minmax(0,1fr)]">
      <div className="rounded-xl border border-border bg-background p-3">
        <p className="text-xs font-bold text-muted-foreground">Sugestões do hot spot</p>
        <ul className="mt-2 space-y-2">
          {suggestions.map((suggestion, index) => {
            const node = trail.find((item) => item.code === suggestion.code);
            const isChosen = suggestion.code === chosen;
            return (
              <li
                key={suggestion.code}
                className={cn(
                  'rounded-lg border px-3 py-2 transition-all duration-standard',
                  t >= 0.05 + index * 0.08 ? 'opacity-100' : 'opacity-0',
                  selected && isChosen ? 'border-gold bg-gold-soft' : 'border-border bg-card',
                )}
              >
                <p className="text-sm font-bold leading-tight text-foreground">
                  <Code className="mr-1.5">{suggestion.code}</Code>
                  {node?.name}
                </p>
                <p className="mt-0.5 text-xs text-muted-foreground">{suggestion.reason}</p>
              </li>
            );
          })}
        </ul>
        <span
          className={cn(
            'mt-3 flex h-9 items-center justify-center rounded-md border border-action-deep bg-action text-sm font-bold text-action-foreground transition-all duration-fast',
            pressed ? 'translate-y-1 shadow-none' : 'shadow-action',
            !selected && 'opacity-40',
          )}
        >
          {applied ? 'Adiantamento aplicado' : 'Adiantar esta'}
        </span>
      </div>

      <div>
        <p className="text-xs font-bold text-muted-foreground">Trilha</p>
        <ol className="relative mt-2" style={{ height: trail.length * ROW_H }}>
          {trail.map((node) => {
            const y = lerp(before.indexOf(node.code), after.indexOf(node.code), move) * ROW_H;
            const isDelayed = node.code === delayed;
            const isChosen = node.code === chosen;
            return (
              <li
                key={node.code}
                className={cn(
                  'absolute inset-x-0 flex h-[34px] items-center gap-2 rounded-lg border px-2.5 text-sm',
                  isDelayed
                    ? 'border-warning/50 bg-warning-soft'
                    : isChosen && applied
                      ? 'z-10 border-gold bg-gold-soft shadow-sm'
                      : 'border-border bg-card',
                )}
                style={{ transform: `translateY(${y}px)` }}
              >
                <span
                  className={cn(
                    'size-2.5 shrink-0 rounded-full',
                    isDelayed ? 'bg-warning' : isChosen && applied ? 'bg-gold' : 'bg-border',
                  )}
                  aria-hidden
                />
                <Code>{node.code}</Code>
                <span className="truncate font-semibold text-foreground">{node.name}</span>
              </li>
            );
          })}
        </ol>
        <p className="mt-2 text-sm text-muted-foreground">
          A escolhida entra logo depois da atrasada.
        </p>
      </div>
    </div>
  );
};
