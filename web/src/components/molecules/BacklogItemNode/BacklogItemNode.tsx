import React from 'react';
import { StatusBadge, type StatusBadgeVariant } from '@/components/atoms/StatusBadge';
import { TactileNode } from '@/components/atoms/TactileNode';
import type { BacklogItem, EstadoNoBacklog } from '@/types/devflow';
import { cn } from '@/utils/cn';
import { ROTULO_ESTADO, formatHoras } from '@/utils/devflow';

export interface BacklogItemNodeProps {
  item: BacklogItem;
  estado: EstadoNoBacklog;
  isSelected?: boolean;
  onSelect?: (item: BacklogItem) => void;
  className?: string;
  style?: React.CSSProperties;
}

const BADGE_POR_ESTADO: Partial<Record<EstadoNoBacklog, { variant: StatusBadgeVariant; label?: string }>> = {
  in_progress: { variant: 'in_progress' },
  accelerate: { variant: 'accelerate' },
  locked: { variant: 'locked' },
};

export const BacklogItemNode: React.FC<BacklogItemNodeProps> = ({
  item,
  estado,
  isSelected = false,
  onSelect,
  className,
  style,
}) => {
  const badge = BADGE_POR_ESTADO[estado];
  const percentual = Math.round(item.percentualAtual);

  return (
    <div className={cn('absolute z-10 -translate-x-1/2 -translate-y-1/2', className)} style={style} data-estado={estado} data-item-id={item.id}>
      <button
        type="button"
        onClick={() => onSelect?.(item)}
        aria-haspopup="dialog"
        aria-label={`Abrir ${item.chave} ${item.titulo}: ${ROTULO_ESTADO[estado]}, ${percentual}% concluído`}
        className="group flex min-h-12 w-40 flex-col items-center rounded-xl select-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-4 sm:w-48"
      >
        <span className="mb-2 flex h-6 items-center">
          {badge && <StatusBadge variant={badge.variant} showIcon={estado !== 'in_progress'} />}
        </span>
        <TactileNode
          status={estado}
          size="md"
          progress={estado === 'in_progress' ? percentual : undefined}
          isSelected={isSelected}
        />
        <span className="mt-3 font-mono text-[11px] font-bold tracking-wide text-primary">{item.chave}</span>
        <span
          title={item.titulo}
          className="line-clamp-2 min-h-[2.5em] max-w-full text-center text-sm font-extrabold leading-tight text-foreground transition-colors duration-fast group-hover:text-primary"
        >
          {item.titulo}
        </span>
        <span className="mt-1 font-mono text-[11px] font-semibold text-muted-foreground">
          {item.storyPoints} SP · {formatHoras(item.horasConsumidas)}/{formatHoras(item.horasEstimadas)}
        </span>
      </button>
    </div>
  );
};

BacklogItemNode.displayName = 'BacklogItemNode';
