import React from 'react';
import { Check, Lock, Minus } from 'lucide-react';
import { cn } from '@/utils/cn';
import type { AppInstance } from './data';

/** O que cada aplicação encaixa em cada ponto variável, desenhado com os dados dela. */
export interface HotViewProps {
  app: AppInstance;
}

const Label: React.FC<{ children: React.ReactNode; tone?: 'core' | 'app' }> = ({
  children,
  tone = 'core',
}) => (
  <p
    className={cn(
      'text-xs font-bold',
      tone === 'app' ? 'text-[var(--app-deep)]' : 'text-muted-foreground',
    )}
  >
    {children}
  </p>
);

const Meter: React.FC<{ value: number; className?: string }> = ({ value, className }) => (
  <span className={cn('relative block h-2.5 overflow-hidden rounded-full bg-muted', className)}>
    <span
      className="absolute inset-y-0 left-0 rounded-full bg-[var(--app)] transition-[width] duration-slow"
      style={{ width: `${value}%` }}
    />
  </span>
);

const CORE_FIELDS = [
  'Nome e código',
  'Início e fim',
  'Prazo esperado',
  'Medições',
  'Posição na trilha',
];

export const ResourceView: React.FC<HotViewProps> = ({ app }) => (
  <div className="overflow-hidden rounded-xl border border-border bg-card">
    <div className="border-b border-border px-4 py-3">
      <p className="font-mono text-[11px] font-semibold text-[var(--app-deep)]">{app.item.code}</p>
      <p className="text-base font-extrabold leading-tight text-foreground">{app.item.title}</p>
    </div>
    <div className="grid sm:grid-cols-2">
      <div className="border-b border-border bg-muted/50 px-4 py-3 sm:border-b-0 sm:border-r">
        <Label>Vem do núcleo, igual para todos</Label>
        <ul className="mt-2 space-y-1.5">
          {CORE_FIELDS.map((field) => (
            <li key={field} className="flex items-center gap-2 text-sm text-foreground/75">
              <Lock className="size-3.5 shrink-0 text-muted-foreground" aria-hidden />
              {field}
            </li>
          ))}
        </ul>
      </div>
      <div className="bg-[var(--app-soft)] px-4 py-3">
        <Label tone="app">Vem do {app.name}</Label>
        <dl className="mt-2 space-y-1.5">
          {app.item.fields.map(([term, value]) => (
            <div key={term} className="flex items-baseline justify-between gap-3 text-sm">
              <dt className="text-foreground/70">{term}</dt>
              <dd className="text-right font-bold text-foreground">{value}</dd>
            </div>
          ))}
        </dl>
      </div>
    </div>
  </div>
);

export const ProgressView: React.FC<HotViewProps> = ({ app }) => (
  <div className="space-y-4">
    <div className="rounded-xl border border-border bg-card p-4">
      <Label>Avanço</Label>
      <div className="mt-2 flex items-baseline justify-between gap-3">
        <p className="text-sm font-bold text-foreground">{app.progress.measured}</p>
        <p className="font-mono text-lg font-semibold tabular-nums text-foreground">
          {app.progress.percent}%
        </p>
      </div>
      <Meter value={app.progress.percent} className="mt-2" />
      <p className="mt-2 text-sm text-muted-foreground">{app.progress.rule}</p>
      {app.progress.note && (
        <span className="mt-2 inline-flex items-center gap-1.5 rounded-full bg-gold-soft px-2.5 py-1 text-xs font-bold text-foreground">
          <Lock className="size-3" aria-hidden />
          {app.progress.note}
        </span>
      )}
    </div>
    <div className="rounded-xl border border-border bg-card p-4">
      <Label>Peso no projeto</Label>
      <div className="mt-2 flex items-baseline justify-between gap-3">
        <p className="text-sm font-bold text-foreground">{app.progress.weight.label}</p>
        <p className="font-mono text-lg font-semibold tabular-nums text-foreground">
          {app.progress.weight.percent.toLocaleString('pt-BR')}%
        </p>
      </div>
      <Meter value={app.progress.weight.percent} className="mt-2" />
      <p className="mt-2 text-sm text-muted-foreground">
        O núcleo usa este peso para somar o avanço na árvore.
      </p>
    </div>
  </div>
);

export const RankingView: React.FC<HotViewProps> = ({ app }) => {
  const { method, fallback, rows, budget } = app.ranking;
  return (
    <div className="rounded-xl border border-border bg-card p-4">
      <Label>Candidatas que o núcleo encontrou</Label>
      <p className="mt-1 text-sm text-foreground/80">{method}</p>
      <ol className="mt-3 space-y-2">
        {rows.map((row) => (
          <li
            key={row.code}
            className={cn(
              'flex items-start gap-3 rounded-lg border px-3 py-2',
              row.picked
                ? 'border-[var(--app)] bg-[var(--app-soft)]'
                : 'border-dashed border-border',
            )}
          >
            <span
              className={cn(
                'mt-0.5 grid size-5 shrink-0 place-items-center rounded-full',
                row.picked ? 'bg-[var(--app)] text-white' : 'bg-muted text-muted-foreground',
              )}
              aria-hidden
            >
              {row.picked ? <Check className="size-3.5" /> : <Minus className="size-3.5" />}
            </span>
            <span className="min-w-0 text-sm leading-snug">
              <span className="mr-1.5 font-mono text-[11px] font-semibold text-[var(--app-deep)]">
                {row.code}
              </span>
              <span className="font-bold text-foreground">{row.name}</span>
              <span className="block text-xs text-muted-foreground">
                <span className="sr-only">{row.picked ? 'Sugerida. ' : 'Não sugerida. '}</span>
                {row.reason}
              </span>
            </span>
          </li>
        ))}
      </ol>
      {budget && (
        <div className="mt-4">
          <div className="flex items-baseline justify-between text-sm">
            <span className="font-bold text-foreground">{budget.label}</span>
            <span className="font-mono text-xs font-semibold tabular-nums text-foreground">
              {budget.used} de {budget.total} pontos
            </span>
          </div>
          <Meter value={(budget.used / budget.total) * 100} className="mt-2" />
        </div>
      )}
      {fallback && (
        <p className="mt-4 border-t border-dashed border-border pt-3 text-sm text-muted-foreground">
          {fallback}
        </p>
      )}
    </div>
  );
};

/** Os passos que ImportadorCronograma.importar() chama, na ordem fixada pelo núcleo. */
const PASSOS_IMPORTACAO = [
  { titulo: 'Cabeçalho do projeto', metodo: 'criarProjeto()', opcional: false },
  { titulo: 'Árvore do cronograma', metodo: 'montarArvore()', opcional: false },
  { titulo: 'Grafo de dependências', metodo: 'montarDependencias()', opcional: true },
];

export const ImportView: React.FC<HotViewProps> = ({ app }) => (
  <div>
    <div className="rounded-xl border border-[var(--app)] bg-[var(--app-soft)] px-4 py-3">
      <Label tone="app">Fonte do {app.name}</Label>
      <p className="mt-0.5 text-sm font-bold text-foreground">{app.import.source}</p>
    </div>
    <ol className="mt-3 space-y-2">
      {PASSOS_IMPORTACAO.map((passo, index) => (
        <li
          key={passo.metodo}
          className="grid grid-cols-[28px_minmax(0,1fr)] gap-3 rounded-xl border border-border bg-card px-3 py-2.5"
        >
          <span className="grid size-7 place-items-center rounded-full bg-primary-deep font-mono text-xs font-semibold text-white">
            {index + 1}
          </span>
          <span className="min-w-0">
            <span className="flex flex-wrap items-baseline gap-x-2">
              <span className="text-sm font-bold text-foreground">{passo.titulo}</span>
              <span className="font-mono text-xs text-foreground/60">
                {passo.metodo}
                {passo.opcional && ' · opcional'}
              </span>
            </span>
            <span className="block text-sm text-foreground/70">{app.import.steps[index]}</span>
          </span>
        </li>
      ))}
    </ol>
    <p className="mt-3 text-sm text-muted-foreground">
      A ordem dos passos é do núcleo; o que cada passo lê é da aplicação. O último é opcional: vazio
      se a aplicação não o sobrescrever.
    </p>
  </div>
);
