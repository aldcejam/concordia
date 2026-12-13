import React from 'react';
import { StatusBadge, type StatusBadgeVariant } from '@/components/atoms/StatusBadge';
import { TactileNode } from '@/components/atoms/TactileNode';
import type { EstadoSecao, SecaoPesquisa } from '@/types/thesisflow';
import { cn } from '@/utils/cn';
import { ROTULO_ESTADO, resumoDoAvanco } from '@/utils/thesisflow';

export interface SecaoPesquisaNodeProps {
  secao: SecaoPesquisa;
  estado: EstadoSecao;
  isSelected?: boolean;
  onSelect?: (secao: SecaoPesquisa) => void;
  className?: string;
  style?: React.CSSProperties;
}

const BADGE_POR_ESTADO: Partial<Record<EstadoSecao, StatusBadgeVariant>> = {
  in_progress: 'in_progress',
  accelerate: 'accelerate',
  locked: 'locked',
};

export const SecaoPesquisaNode: React.FC<SecaoPesquisaNodeProps> = ({ secao, estado, isSelected = false, onSelect, className, style }) => {
  const badge = BADGE_POR_ESTADO[estado];
  const percentual = Math.round(secao.percentualAtual);
  const riscos = [secao.requerComiteEtica && 'comitê de ética', secao.requerCluster && 'cluster'].filter(Boolean).join(' e ');

  return (
    <div className={cn('absolute z-10 -translate-x-1/2 -translate-y-1/2', className)} style={style} data-estado={estado} data-secao-id={secao.id}>
      <button
        type="button"
        onClick={() => onSelect?.(secao)}
        aria-haspopup="dialog"
        aria-label={`Abrir ${secao.codigo} ${secao.titulo}: ${ROTULO_ESTADO[estado]}, ${percentual}% concluída`}
        className="group flex min-h-12 w-40 flex-col items-center rounded-xl select-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-4 sm:w-48"
      >
        <span className="mb-2 flex h-6 items-center">
          {badge && <StatusBadge variant={badge} showIcon={estado !== 'in_progress'} />}
        </span>
        <TactileNode status={estado} size="md" progress={estado === 'in_progress' ? percentual : undefined} isSelected={isSelected} />
        <span className="mt-3 font-mono text-[11px] font-bold tracking-wide text-primary">{secao.codigo}</span>
        <span
          title={secao.titulo}
          className="line-clamp-2 min-h-[2.5em] max-w-full text-center text-sm font-extrabold leading-tight text-foreground transition-colors duration-fast group-hover:text-primary"
        >
          {secao.titulo}
        </span>
        <span className="mt-1 font-mono text-[11px] font-semibold text-muted-foreground">{resumoDoAvanco(secao)}</span>
        {riscos && <span className="mt-0.5 font-mono text-[10px] font-bold uppercase text-action-deep">depende de {riscos}</span>}
      </button>
    </div>
  );
};

SecaoPesquisaNode.displayName = 'SecaoPesquisaNode';
