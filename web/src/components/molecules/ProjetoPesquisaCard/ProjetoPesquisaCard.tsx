import React from 'react';
import { ArrowRight, BookOpen, GraduationCap } from 'lucide-react';
import { MetricChip } from '@/components/atoms/MetricChip';
import type { ProjetoPesquisa, StatusProjetoPesquisa } from '@/types/thesisflow';
import { cn } from '@/utils/cn';
import { formatPercentual } from '@/utils/thesisflow';

export interface ProjetoPesquisaCardProps {
  projeto: ProjetoPesquisa;
  onOpen?: (projeto: ProjetoPesquisa) => void;
  className?: string;
}

const ROTULO_STATUS: Record<StatusProjetoPesquisa, string> = {
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDA: 'Concluído',
  CANCELADA: 'Cancelado',
  EM_PLANEJAMENTO: 'Em planejamento',
  PAUSADA: 'Pausado',
};

const CHIP_STATUS: Record<StatusProjetoPesquisa, 'primary' | 'success' | 'warning' | 'neutral' | 'action'> = {
  EM_ANDAMENTO: 'primary',
  CONCLUIDA: 'success',
  CANCELADA: 'warning',
  EM_PLANEJAMENTO: 'neutral',
  PAUSADA: 'action',
};

export const ProjetoPesquisaCard: React.FC<ProjetoPesquisaCardProps> = ({ projeto, onOpen, className }) => {
  const progresso = Math.min(100, Math.max(0, projeto.progresso));
  return (
    <button
      type="button"
      onClick={() => onOpen?.(projeto)}
      className={cn(
        'group flex min-h-12 w-full flex-col gap-4 rounded-2xl border border-border bg-card p-5 text-left shadow-sm transition-all duration-fast hover:-translate-y-0.5 hover:border-primary/40 hover:shadow-tactile focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
        className,
      )}
    >
      <div className="flex items-start justify-between gap-3">
        <h3 className="text-lg font-extrabold leading-snug text-foreground">{projeto.titulo}</h3>
        <ArrowRight
          className="mt-1 size-5 shrink-0 text-muted-foreground transition-transform duration-fast group-hover:translate-x-1 group-hover:text-primary"
          aria-hidden
        />
      </div>

      <div className="space-y-1 text-xs text-muted-foreground">
        <p className="flex items-center gap-2">
          <GraduationCap className="size-4 shrink-0" aria-hidden />
          <span className="truncate">
            {projeto.autor ? `${projeto.autor} · ` : ''}orientação de {projeto.orientador}
          </span>
        </p>
        {projeto.programa && <p className="truncate pl-6 font-mono">{projeto.programa}</p>}
      </div>

      <div className="flex flex-wrap gap-2">
        <MetricChip variant={CHIP_STATUS[projeto.status]} label={ROTULO_STATUS[projeto.status]} />
        <MetricChip icon={<BookOpen className="size-3.5" aria-hidden />} label="Seções" value={projeto.totalSecoes} />
        <MetricChip label="Páginas validadas" value={`${projeto.totalPaginasValidadas}/${projeto.totalMetaPaginas}`} />
      </div>

      <div>
        <div className="mb-1 flex justify-between font-mono text-[10px] font-bold uppercase tracking-wider text-muted-foreground">
          <span>Progresso do trabalho</span>
          <span className="text-primary">{formatPercentual(progresso)}</span>
        </div>
        <div
          className="h-2 overflow-hidden rounded-full bg-muted shadow-inner"
          role="progressbar"
          aria-valuenow={progresso}
          aria-valuemin={0}
          aria-valuemax={100}
          aria-label={`Progresso de ${projeto.titulo}: ${formatPercentual(progresso)}`}
        >
          <div className="h-full rounded-full bg-primary transition-all duration-slow" style={{ width: `${progresso}%` }} />
        </div>
      </div>
    </button>
  );
};

ProjetoPesquisaCard.displayName = 'ProjetoPesquisaCard';
