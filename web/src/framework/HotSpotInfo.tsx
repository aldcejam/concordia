import React, { useEffect, useId, useRef, useState } from 'react';
import { Info, X } from 'lucide-react';
import { cn } from '@/utils/cn';
import { APPS, type AppInstance, type HotSpot } from './data';

/**
 * Ícone do encaixe que abre o detalhe do hot spot: o que o framework pede, como a aplicação ligada na chave
 * o preenche e, para comparar, o que as outras aplicações encaixam no mesmo lugar.
 *
 * O painel ocupa a largura do encaixe (o pai precisa ser `relative`), então nunca sai da tela.
 */
export const HotSpotInfo: React.FC<{ hot: HotSpot; app: AppInstance }> = ({ hot, app }) => {
  const [open, setOpen] = useState(false);
  const buttonRef = useRef<HTMLButtonElement>(null);
  const panelRef = useRef<HTMLDivElement>(null);
  const id = useId();
  const plug = app.plugs[hot.id];
  const others = APPS.filter((other) => other.id !== app.id);

  useEffect(() => {
    if (!open) return;
    panelRef.current?.focus();
    const close = (returnFocus: boolean) => {
      setOpen(false);
      if (returnFocus) buttonRef.current?.focus();
    };
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target as Node;
      if (!panelRef.current?.contains(target) && !buttonRef.current?.contains(target)) close(false);
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') close(true);
    };
    document.addEventListener('pointerdown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('pointerdown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [open]);

  return (
    <>
      <button
        ref={buttonRef}
        type="button"
        aria-expanded={open}
        aria-controls={`${id}-painel`}
        aria-label={`Ver o hot spot “${hot.title}” em detalhe no ${app.name}`}
        title="Ver em detalhe"
        onClick={() => setOpen((value) => !value)}
        className={cn(
          'grid size-8 shrink-0 place-items-center rounded-full transition-colors duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
          open
            ? 'bg-[var(--app)] text-white'
            : 'text-muted-foreground hover:bg-muted hover:text-foreground',
        )}
      >
        <Info className="size-[18px]" aria-hidden />
      </button>

      {open && (
        <div
          ref={panelRef}
          id={`${id}-painel`}
          role="dialog"
          aria-labelledby={`${id}-titulo`}
          tabIndex={-1}
          className="landing-rise absolute inset-x-0 top-12 z-popover rounded-2xl border border-border bg-popover p-4 text-left shadow-[0_24px_48px_-16px_rgba(0,0,0,0.35)] focus:outline-none"
        >
          <div className="flex items-start justify-between gap-3">
            <div>
              <HotSpotTag />
              <p
                id={`${id}-titulo`}
                className="mt-2 text-lg font-extrabold leading-tight text-foreground"
              >
                {hot.title}
              </p>
            </div>
            <button
              type="button"
              aria-label="Fechar"
              onClick={() => {
                setOpen(false);
                buttonRef.current?.focus();
              }}
              className="grid size-8 shrink-0 place-items-center rounded-full text-muted-foreground hover:bg-muted hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
            >
              <X className="size-4" aria-hidden />
            </button>
          </div>

          <p className="mt-3 text-xs font-bold text-muted-foreground">O framework pede</p>
          <ul className="mt-1.5 space-y-1">
            {hot.asks.map((ask) => (
              <li key={ask} className="flex gap-2 text-sm text-foreground/80">
                <span
                  className="mt-[7px] size-1.5 shrink-0 rounded-full bg-primary-deep"
                  aria-hidden
                />
                {ask}
              </li>
            ))}
          </ul>

          <div className="mt-4 rounded-xl border border-[var(--app)] bg-[var(--app-soft)] p-3">
            <p className="text-xs font-bold text-[var(--app-deep)]">No {app.name}</p>
            <p className="mt-0.5 text-sm font-extrabold text-foreground">{plug.name}</p>
            <p className="mt-1 text-sm leading-relaxed text-foreground/80">{plug.detail}</p>
            <p className="mt-2 font-mono text-[12px] text-foreground/70">{plug.className}</p>
          </div>

          {others.length > 0 && (
            <>
              <p className="mt-4 text-xs font-bold text-muted-foreground">
                No mesmo lugar, outras aplicações encaixam
              </p>
              <ul className="mt-1.5 space-y-2">
                {others.map((other) => (
                  <li
                    key={other.id}
                    className={cn(other.tone, 'border-l-[3px] border-[var(--app)] pl-3 text-sm')}
                  >
                    <span className="font-bold text-foreground">
                      {other.name}: {other.plugs[hot.id].name}.
                    </span>{' '}
                    <span className="text-foreground/70">{other.plugs[hot.id].summary}</span>
                  </li>
                ))}
              </ul>
            </>
          )}

          <p className="mt-4 border-t border-dashed border-border pt-3 text-xs text-muted-foreground">
            No framework: <span className="font-mono text-foreground/75">{hot.classes}</span>
          </p>
        </div>
      )}
    </>
  );
};

export const HotSpotTag: React.FC<{ className?: string }> = ({ className }) => (
  <span
    className={cn(
      'inline-flex shrink-0 items-center rounded-full bg-[var(--app-soft)] px-2 py-0.5 text-[11px] font-bold text-[var(--app-deep)]',
      className,
    )}
  >
    Hot spot
  </span>
);
