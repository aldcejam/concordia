import React, { useMemo } from 'react';
import { ListTree, RefreshCw } from 'lucide-react';
import { TactileButton } from '@/components/atoms/TactileButton';
import type { BacklogItem, Epico } from '@/types/devflow';
import { agruparPorEpico } from '@/utils/devflow';
import { TrilhaSecao } from './components/TrilhaSecao';

export interface SprintTrailProps {
  epicos: Epico[];
  itens: BacklogItem[];
  adiantaveisIds?: ReadonlySet<string>;
  selectedItemId?: string | null;
  onSelectItem?: (item: BacklogItem) => void;
  isLoading?: boolean;
  errorMessage?: string | null;
  onRetry?: () => void;
  className?: string;
}

const SEM_ADIANTAVEIS: ReadonlySet<string> = new Set();

export const SprintTrail: React.FC<SprintTrailProps> = ({
  epicos,
  itens,
  adiantaveisIds = SEM_ADIANTAVEIS,
  selectedItemId = null,
  onSelectItem,
  isLoading = false,
  errorMessage = null,
  onRetry,
  className = '',
}) => {
  const secoes = useMemo(() => agruparPorEpico(epicos, itens), [epicos, itens]);
  const tudoConcluido = itens.length > 0 && itens.every((item) => item.percentualAtual >= 100);

  if (isLoading) {
    return (
      <div className={`mx-auto max-w-2xl space-y-4 px-4 py-8 ${className}`} role="status" aria-busy="true" aria-label="Carregando trilha do sprint">
        <div className="h-32 animate-pulse rounded-lg border border-border bg-card/70" />
        <div className="h-72 animate-pulse rounded-2xl border border-border bg-card/70" />
      </div>
    );
  }

  if (errorMessage) {
    return (
      <div className={`mx-auto max-w-2xl px-4 py-8 ${className}`}>
        <div role="alert" className="rounded-2xl border border-warning/40 bg-warning-soft p-6 text-center">
          <p className="text-sm font-bold text-warning">{errorMessage}</p>
          {onRetry && (
            <TactileButton variant="outline" size="sm" className="mt-3" onClick={onRetry} leftIcon={<RefreshCw className="size-3.5" />}>
              Tentar novamente
            </TactileButton>
          )}
        </div>
      </div>
    );
  }

  if (itens.length === 0) {
    return (
      <div className={`mx-auto max-w-2xl px-4 py-8 ${className}`}>
        <div role="status" className="rounded-2xl border border-dashed border-border bg-card/80 p-10 text-center">
          <ListTree className="mx-auto size-10 text-muted-foreground" aria-hidden />
          <h2 className="mt-3 text-lg font-extrabold text-foreground">Este projeto ainda não tem itens no backlog</h2>
          <p className="mt-1 text-sm text-muted-foreground">Importe um backlog em JSON para montar a trilha do sprint.</p>
        </div>
      </div>
    );
  }

  return (
    <div className={`mx-auto max-w-5xl space-y-12 px-4 pb-24 pt-6 sm:px-6 lg:px-8 ${className}`}>
      {secoes.map((secao, indice) => (
        <TrilhaSecao
          key={secao.id}
          secao={secao}
          adiantaveis={adiantaveisIds}
          selectedItemId={selectedItemId}
          onSelectItem={onSelectItem}
          marcoFinal={indice === secoes.length - 1 && secao.itens.length > 0 ? { concluido: tudoConcluido } : undefined}
        />
      ))}
    </div>
  );
};

SprintTrail.displayName = 'SprintTrail';
