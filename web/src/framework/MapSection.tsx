import React, { useEffect, useRef, useState } from 'react';
import { Lock, RotateCcw } from 'lucide-react';
import { cn } from '@/utils/cn';
import { clamp01, prefersReducedMotion } from '@/landing/lib/motion';
import {
  APPS,
  FROZEN,
  HOT,
  type AppInstance,
  type FrozenId,
  type HotId,
  type HotSpot,
} from './data';
import { HotSpotInfo, HotSpotTag } from './HotSpotInfo';
import { HOT_VIEWS, SCENES } from './registry';

type Selection = { kind: 'frozen'; id: FrozenId } | { kind: 'hot'; id: HotId };

const LEFT: HotId[] = ['recurso', 'importacao'];
const RIGHT: HotId[] = ['progresso', 'recomendacao'];
const SCENE_MS = 6200;
const SWAP_MS = 200;

/** A troca de aplicação tira as peças antigas antes de encaixar as novas; o núcleo não se mexe. */
function useSwap(selected: AppInstance) {
  const [shown, setShown] = useState(selected);
  const [leaving, setLeaving] = useState(false);
  useEffect(() => {
    if (selected.id === shown.id) return;
    if (prefersReducedMotion()) {
      setShown(selected);
      return;
    }
    setLeaving(true);
    const timer = window.setTimeout(() => {
      setShown(selected);
      setLeaving(false);
    }, SWAP_MS);
    return () => window.clearTimeout(timer);
  }, [selected, shown.id]);
  return { shown, leaving };
}

function useSceneClock(key: string, active: boolean) {
  const [t, setT] = useState(1);
  const [run, setRun] = useState(0);
  useEffect(() => {
    if (!active) return;
    if (prefersReducedMotion()) {
      setT(1);
      return;
    }
    const start = performance.now();
    let frame = 0;
    const tick = (now: number) => {
      const value = clamp01((now - start) / SCENE_MS);
      setT(value);
      if (value < 1) frame = requestAnimationFrame(tick);
    };
    setT(0);
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [key, run, active]);
  return { t, replay: () => setRun((value) => value + 1) };
}

function useSeenOnce(ref: React.RefObject<HTMLElement>) {
  const [seen, setSeen] = useState(false);
  useEffect(() => {
    const element = ref.current;
    if (!element || seen) return;
    const observer = new IntersectionObserver(([entry]) => entry.isIntersecting && setSeen(true), {
      threshold: 0.35,
    });
    observer.observe(element);
    return () => observer.disconnect();
  }, [ref, seen]);
  return seen;
}

export const MapSection: React.FC = () => {
  const [appId, setAppId] = useState(APPS[0].id);
  const [selection, setSelection] = useState<Selection>({ kind: 'frozen', id: 'precedencias' });
  const { shown, leaving } = useSwap(APPS.find((app) => app.id === appId) ?? APPS[0]);
  const detailRef = useRef<HTMLDivElement>(null);
  const seen = useSeenOnce(detailRef);
  const clock = useSceneClock(
    `${selection.kind}:${selection.id}:${shown.id}`,
    seen && selection.kind === 'frozen',
  );

  const select = (next: Selection) => {
    setSelection(next);
    const detail = detailRef.current;
    if (detail && detail.getBoundingClientRect().top > window.innerHeight * 0.55) {
      detail.scrollIntoView({
        behavior: prefersReducedMotion() ? 'auto' : 'smooth',
        block: 'start',
      });
    }
  };

  const isSelected = (kind: Selection['kind'], id: string) =>
    selection.kind === kind && selection.id === id;

  return (
    <section
      id="mapa"
      aria-labelledby="mapa-titulo"
      className="scroll-mt-16 border-t border-border bg-background"
    >
      <div className="mx-auto max-w-[1500px] px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
        <div className="flex flex-wrap items-end justify-between gap-6">
          <div className="max-w-[640px]">
            <h2
              id="mapa-titulo"
              className="text-4xl font-extrabold leading-[1.05] tracking-[-0.03em] text-foreground sm:text-5xl"
            >
              O mapa do Chronos
            </h2>
            <p className="mt-4 max-w-[58ch] text-lg leading-relaxed text-foreground/75">
              No centro, os pontos fixos (frozen spots): o que o framework resolve uma vez para
              todas as aplicações. Em volta, os pontos variáveis (hot spots), onde cada aplicação
              encaixa as regras do seu domínio. Troque a aplicação e veja o que muda.
            </p>
          </div>
          <AppSwitch value={appId} onChange={setAppId} />
        </div>

        <div className="mt-10 grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(300px,1.05fr)_minmax(0,1fr)] lg:gap-8">
          <div className="order-2 grid gap-4 sm:grid-cols-2 lg:order-1 lg:grid-cols-1 lg:grid-rows-2 lg:gap-6">
            {LEFT.map((id) => (
              <Socket
                key={id}
                hot={HOT.find((spot) => spot.id === id)!}
                app={shown}
                side="left"
                leaving={leaving}
                selected={isSelected('hot', id)}
                onSelect={() => select({ kind: 'hot', id })}
              />
            ))}
          </div>

          <Core
            className="order-1 lg:order-2"
            selected={selection.kind === 'frozen' ? selection.id : null}
            onSelect={(id) => select({ kind: 'frozen', id })}
          />

          <div className="order-3 grid gap-4 sm:grid-cols-2 lg:grid-cols-1 lg:grid-rows-2 lg:gap-6">
            {RIGHT.map((id) => (
              <Socket
                key={id}
                hot={HOT.find((spot) => spot.id === id)!}
                app={shown}
                side="right"
                leaving={leaving}
                selected={isSelected('hot', id)}
                onSelect={() => select({ kind: 'hot', id })}
              />
            ))}
          </div>
        </div>

        <div ref={detailRef} className="scroll-mt-20">
          <Detail
            selection={selection}
            app={shown}
            leaving={leaving}
            t={clock.t}
            onReplay={clock.replay}
          />
        </div>
      </div>
    </section>
  );
};

const AppSwitch: React.FC<{ value: string; onChange: (id: string) => void }> = ({
  value,
  onChange,
}) => {
  const refs = useRef<(HTMLButtonElement | null)[]>([]);
  const onKeyDown = (event: React.KeyboardEvent, index: number) => {
    const delta =
      event.key === 'ArrowRight' || event.key === 'ArrowDown'
        ? 1
        : event.key === 'ArrowLeft' || event.key === 'ArrowUp'
          ? -1
          : 0;
    if (!delta) return;
    event.preventDefault();
    const next = (index + delta + APPS.length) % APPS.length;
    onChange(APPS[next].id);
    refs.current[next]?.focus();
  };

  return (
    <div
      role="radiogroup"
      aria-label="Aplicação encaixada no framework"
      className="inline-flex rounded-2xl border border-border bg-card p-1.5 shadow-sm"
    >
      {APPS.map((app, index) => {
        const active = app.id === value;
        const Icon = app.icon;
        return (
          <button
            key={app.id}
            ref={(element) => {
              refs.current[index] = element;
            }}
            type="button"
            role="radio"
            aria-checked={active}
            tabIndex={active ? 0 : -1}
            onClick={() => onChange(app.id)}
            onKeyDown={(event) => onKeyDown(event, index)}
            className={cn(
              app.tone,
              'flex items-center gap-3 rounded-xl px-4 py-2.5 text-left transition-colors duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
              active
                ? 'bg-[var(--app)] text-white shadow-[0_3px_0_var(--app-deep)]'
                : 'text-foreground hover:bg-muted',
            )}
          >
            <Icon className="size-5 shrink-0" aria-hidden />
            <span>
              <span className="block text-sm font-extrabold leading-tight">{app.name}</span>
              <span
                className={cn('block text-xs', active ? 'text-white/80' : 'text-muted-foreground')}
              >
                {app.domain}
              </span>
            </span>
          </button>
        );
      })}
    </div>
  );
};

const Core: React.FC<{
  selected: FrozenId | null;
  onSelect: (id: FrozenId) => void;
  className?: string;
}> = ({ selected, onSelect, className }) => (
  <div
    className={cn(
      'landing-dark-grid relative rounded-3xl bg-primary-deep p-5 text-white shadow-[0_24px_50px_-24px_rgba(0,0,0,0.6)] sm:p-6',
      className,
    )}
  >
    <div className="flex items-center justify-between gap-3">
      <p className="whitespace-nowrap text-lg font-extrabold">Núcleo Chronos</p>
      <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-full bg-white/10 px-2.5 py-1 text-xs font-bold text-white/80">
        <Lock className="size-3" aria-hidden />
        Igual em todas
      </span>
    </div>
    <ul className="mt-4 space-y-2">
      {FROZEN.map((spot) => {
        const active = spot.id === selected;
        return (
          <li key={spot.id}>
            <button
              type="button"
              aria-pressed={active}
              onClick={() => onSelect(spot.id)}
              className={cn(
                'w-full rounded-xl px-4 py-3 text-left transition-colors duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white focus-visible:ring-offset-2 focus-visible:ring-offset-primary-deep',
                active
                  ? 'bg-white text-primary-deep'
                  : 'bg-white/[0.08] text-white ring-1 ring-inset ring-white/15 hover:bg-white/15',
              )}
            >
              <span className="block text-[15px] font-extrabold leading-tight">{spot.title}</span>
            </button>
          </li>
        );
      })}
    </ul>
  </div>
);

const Socket: React.FC<{
  hot: HotSpot;
  app: AppInstance;
  side: 'left' | 'right';
  leaving: boolean;
  selected: boolean;
  onSelect: () => void;
}> = ({ hot, app, side, leaving, selected, onSelect }) => {
  const plug = app.plugs[hot.id];
  return (
    <div
      className={cn(
        app.tone,
        'relative flex flex-col rounded-2xl border-2 border-dashed bg-background p-3 transition-colors duration-fast',
        selected ? 'border-action' : 'border-border',
      )}
    >
      <div className="flex items-center gap-2 pb-2 pl-1">
        <HotSpotTag />
        <span className="min-w-0 flex-1 text-sm font-extrabold leading-tight text-foreground">
          {hot.title}
        </span>
        <HotSpotInfo hot={hot} app={app} />
      </div>
      <button
        type="button"
        aria-pressed={selected}
        onClick={onSelect}
        key={app.id}
        style={{ '--plug-from': side === 'left' ? -1 : 1 } as React.CSSProperties}
        className={cn(
          'flex-1 rounded-xl bg-[var(--app)] px-4 py-3 text-left text-white shadow-[0_4px_0_var(--app-deep)] transition-transform duration-fast hover:-translate-y-0.5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
          leaving ? 'plug-out' : 'plug-in',
        )}
      >
        <span className="block text-xs font-bold text-white/75">{app.name}</span>
        <span className="block text-base font-extrabold leading-tight">{plug.name}</span>
        <span className="mt-1 block text-sm leading-snug text-white/85">{plug.summary}</span>
      </button>
      {/* O encaixe: a haste liga a peça ao núcleo e assume a cor da aplicação. */}
      <span
        aria-hidden
        className={cn(
          'absolute top-1/2 hidden h-3 w-8 -translate-y-1/2 rounded-full bg-[var(--app)] transition-colors duration-standard lg:block',
          side === 'left' ? '-right-[34px]' : '-left-[34px]',
        )}
      />
    </div>
  );
};

const Detail: React.FC<{
  selection: Selection;
  app: AppInstance;
  leaving: boolean;
  t: number;
  onReplay: () => void;
}> = ({ selection, app, leaving, t, onReplay }) => {
  const frozen =
    selection.kind === 'frozen' ? FROZEN.find((spot) => spot.id === selection.id)! : null;
  const hot = selection.kind === 'hot' ? HOT.find((spot) => spot.id === selection.id)! : null;
  const Scene = frozen ? SCENES[frozen.id] : null;
  const HotView = hot ? HOT_VIEWS[hot.id] : null;

  return (
    <div
      className={cn(
        app.tone,
        'mt-8 grid gap-8 rounded-3xl border border-border bg-card p-5 shadow-sm sm:p-8 lg:mt-10 lg:grid-cols-[minmax(0,0.8fr)_minmax(0,1.2fr)] lg:gap-12',
      )}
    >
      <div aria-live="polite">
        <p
          className={cn(
            'inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-bold',
            frozen ? 'bg-primary-deep text-white' : 'bg-[var(--app-soft)] text-[var(--app-deep)]',
          )}
        >
          {frozen ? <Lock className="size-3" aria-hidden /> : null}
          {frozen ? 'Frozen spot' : 'Hot spot'}
        </p>
        <h3 className="mt-4 text-3xl font-extrabold leading-tight tracking-[-0.02em] text-foreground">
          {frozen?.title ?? hot?.title}
        </h3>

        {frozen && (
          <>
            <p className="mt-3 text-lg leading-relaxed text-foreground/80">{frozen.solves}</p>
            <p className="mt-4 border-l-[3px] border-action pl-4 text-base leading-relaxed text-foreground/70">
              Sem o núcleo, {frozen.without}
            </p>
          </>
        )}

        {hot && (
          <>
            <p className="mt-4 text-sm font-bold text-muted-foreground">O framework pede</p>
            <ul className="mt-2 space-y-1.5">
              {hot.asks.map((ask) => (
                <li key={ask} className="flex gap-2 text-base text-foreground/80">
                  <span
                    className="mt-2.5 size-1.5 shrink-0 rounded-full bg-[var(--app)]"
                    aria-hidden
                  />
                  {ask}
                </li>
              ))}
            </ul>
            <p className="mt-5 text-sm font-bold text-muted-foreground">O {app.name} encaixa</p>
            <p className="mt-1 text-base font-bold text-foreground">{app.plugs[hot.id].name}</p>
            <p className="text-base text-foreground/75">{app.plugs[hot.id].summary}</p>
          </>
        )}

        <p className="mt-6 text-sm text-muted-foreground">
          No código:{' '}
          <span className="font-mono text-[13px] text-foreground/80">
            {frozen ? frozen.classes : `${hot!.classes} → ${app.plugs[hot!.id].className}`}
          </span>
        </p>
      </div>

      <div className={cn('min-w-0 transition-opacity duration-fast', leaving && 'opacity-0')}>
        {Scene && (
          <div className="rounded-2xl border border-border bg-background p-4 sm:p-5">
            <div className="mb-4 flex items-center justify-between gap-3">
              <p className="text-sm font-bold text-foreground">
                Com os nomes do <span className="text-[var(--app-deep)]">{app.name}</span>
              </p>
              <button
                type="button"
                onClick={onReplay}
                className="inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-sm font-bold text-primary hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              >
                <RotateCcw className="size-3.5" aria-hidden />
                Ver de novo
              </button>
            </div>
            <Scene t={t} app={app} />
          </div>
        )}
        {HotView && <HotView app={app} />}
      </div>
    </div>
  );
};
