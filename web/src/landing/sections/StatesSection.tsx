import React, { useState } from 'react';
import { AlertTriangle, ChevronDown, LockKeyhole, Sparkles } from 'lucide-react';
import { TactileNode } from '@/components/atoms/TactileNode/TactileNode';
import type { NodeStatus } from '@/types/timeline';
import { cn } from '@/utils/cn';

interface StateInfo {
  status: NodeStatus;
  name: string;
  text: string;
  /** Como o estado aparece no card da trilha (mesmas classes da TimelinePage). */
  sample: React.ReactNode;
}

const pill = 'inline-flex items-center gap-2 rounded-full px-4 py-1.5 text-[10px] font-extrabold uppercase tracking-widest shadow-sm';

const STATES: StateInfo[] = [
  {
    status: 'completed',
    name: 'Concluída',
    text: 'Serviço 100% medido. Libera as etapas que dependem dele.',
    sample: <span className={cn(pill, 'border border-emerald-200 bg-emerald-100 text-emerald-800')}>Concluído <ChevronDown className="size-3 opacity-50" /></span>,
  },
  {
    status: 'in_progress',
    name: 'Em execução',
    text: 'O anel terracota mostra quanto já foi medido, em relação à quantidade orçada.',
    sample: <span className={cn(pill, 'border border-blue-200 bg-blue-100 text-blue-800')}>65% medido <ChevronDown className="size-3 opacity-50" /></span>,
  },
  {
    status: 'delayed',
    name: 'Atrasada',
    text: 'Atraso ou impedimento registrado. Soma no contador de alertas do topo da trilha.',
    sample: (
      <span className="inline-flex items-center gap-1.5 rounded-xl border border-warning/30 bg-warning/15 px-3 py-1 text-xs font-bold">
        <AlertTriangle className="size-3.5 text-warning" /> Atraso: 7d • Fornecedor atrasou as grelhas
      </span>
    ),
  },
  {
    status: 'accelerate',
    name: 'Adiantável',
    text: 'Frente livre que pode compensar um atraso sem quebrar nenhuma dependência.',
    sample: (
      <span className="inline-flex items-center gap-1.5 rounded-xl border border-gold/40 bg-gold/15 px-3 py-1 text-xs font-bold shadow-sm">
        <Sparkles className="size-3.5" /> Adiantada via IA para compensar atraso
      </span>
    ),
  },
  {
    status: 'locked',
    name: 'Bloqueada',
    text: 'Espera uma predecessora obrigatória e mostra o código de quem ela espera.',
    sample: (
      <span className={cn(pill, 'border border-concrete/40 bg-muted text-muted-foreground')}>
        <LockKeyhole className="size-3" /> Bloqueada • aguarda 4.1.2
      </span>
    ),
  },
  {
    status: 'planned',
    name: 'Orçada',
    text: 'Está no orçamento e ainda não tem medição.',
    sample: <span className={cn(pill, 'border border-primary-deep bg-primary-deep text-white')}>Orçado • sem medição</span>,
  },
];

/** Legenda interativa feita com o átomo TactileNode do design system. */
export const StatesSection: React.FC = () => {
  const [selected, setSelected] = useState(0);
  const current = STATES[selected];

  return (
    <section id="estados" className="scroll-mt-16 bg-card">
      <div className="mx-auto grid max-w-[1500px] gap-12 px-4 py-20 sm:px-6 lg:grid-cols-[minmax(0,0.8fr)_minmax(0,1.2fr)] lg:px-8 lg:py-28">
        <div className="max-w-[46ch]">
          <h2 className="text-4xl font-extrabold leading-[1.05] tracking-[-0.03em] text-foreground sm:text-5xl">Seis estados, lidos de longe.</h2>
          <p className="mt-5 text-lg leading-relaxed text-foreground/75">
            Cor e ícone dizem o estado antes de qualquer número. Verde avança, vermelho pede atenção, cinza espera e dourado é oportunidade.
          </p>
        </div>

        <div>
          <div role="radiogroup" aria-label="Estados da trilha" className="relative flex flex-wrap items-center justify-between gap-y-8">
            <span aria-hidden className="absolute left-8 right-8 top-1/2 hidden border-t-[3px] border-dashed border-border sm:block" />
            {STATES.map((state, index) => (
              <button
                key={state.status}
                type="button"
                role="radio"
                aria-checked={index === selected}
                aria-label={state.name}
                onClick={() => setSelected(index)}
                className="group relative w-1/3 focus-visible:outline-none sm:w-auto"
              >
                {/* O anel de seleção fica no invólucro: o box-shadow de .node-tactile encobre o ring do próprio átomo. */}
                <span
                  className={cn(
                    'mx-auto block w-fit rounded-full ring-offset-4 ring-offset-card transition-shadow duration-fast group-focus-visible:ring-4 group-focus-visible:ring-ring',
                    index === selected && 'ring-4 ring-action',
                  )}
                >
                  <TactileNode status={state.status} size="md" progress={state.status === 'in_progress' ? 65 : undefined} isPulsing={false} />
                </span>
                <span className={cn('mt-3 block text-center text-sm font-bold', index === selected ? 'text-foreground' : 'text-muted-foreground')}>{state.name}</span>
              </button>
            ))}
          </div>

          <div key={current.status} className="landing-rise mt-10 rounded-2xl border border-border bg-background p-6 blueprint-grid">
            <p className="text-2xl font-extrabold text-foreground">{current.name}</p>
            <p className="mt-1 max-w-[60ch] text-base leading-relaxed text-foreground/75">{current.text}</p>
            <div className="mt-5 flex flex-wrap items-center gap-3 border-t border-dashed border-border pt-5">
              <span className="text-sm font-semibold text-muted-foreground">No card da etapa:</span>
              {current.sample}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};
