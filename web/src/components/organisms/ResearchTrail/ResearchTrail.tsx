import React, { useMemo } from 'react';
import { BookOpen, RefreshCw } from 'lucide-react';
import { TactileButton } from '@/components/atoms/TactileButton';
import type { BlocoPesquisa, SecaoPesquisa } from '@/types/thesisflow';
import { agruparPorBloco } from '@/utils/thesisflow';
import { TrilhaBloco } from './components/TrilhaBloco';

export interface ResearchTrailProps {
  blocos: BlocoPesquisa[];
  secoes: SecaoPesquisa[];
  adiantaveisIds?: ReadonlySet<string>;
  selectedSecaoId?: string | null;
  onSelectSecao?: (secao: SecaoPesquisa) => void;
  isLoading?: boolean;
  errorMessage?: string | null;
  onRetry?: () => void;
  className?: string;
}

const SEM_ADIANTAVEIS: ReadonlySet<string> = new Set();

export const ResearchTrail: React.FC<ResearchTrailProps> = ({
  blocos,
  secoes,
  adiantaveisIds = SEM_ADIANTAVEIS,
  selectedSecaoId = null,
  onSelectSecao,
  isLoading = false,
  errorMessage = null,
  onRetry,
  className = '',
}) => {
  const grupos = useMemo(() => agruparPorBloco(blocos, secoes), [blocos, secoes]);
  const tudoConcluido = secoes.length > 0 && secoes.every((secao) => secao.percentualAtual >= 100);

  if (isLoading) {
    return (
      <div className={`mx-auto max-w-2xl space-y-4 px-4 py-8 ${className}`} role="status" aria-busy="true" aria-label="Carregando trilha do trabalho">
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

  if (secoes.length === 0) {
    return (
      <div className={`mx-auto max-w-2xl px-4 py-8 ${className}`}>
        <div role="status" className="rounded-2xl border border-dashed border-border bg-card/80 p-10 text-center">
          <BookOpen className="mx-auto size-10 text-muted-foreground" aria-hidden />
          <h2 className="mt-3 text-lg font-extrabold text-foreground">Este trabalho ainda não tem seções</h2>
          <p className="mt-1 text-sm text-muted-foreground">Importe o sumário em Markdown ou a estrutura em JSON para montar a trilha.</p>
        </div>
      </div>
    );
  }

  return (
    <div className={`mx-auto max-w-5xl space-y-12 px-4 pb-24 pt-6 sm:px-6 lg:px-8 ${className}`}>
      {grupos.map((grupo, indice) => (
        <TrilhaBloco
          key={grupo.id}
          grupo={grupo}
          adiantaveis={adiantaveisIds}
          selectedSecaoId={selectedSecaoId}
          onSelectSecao={onSelectSecao}
          marcoFinal={indice === grupos.length - 1 && grupo.secoes.length > 0 ? { concluido: tudoConcluido } : undefined}
        />
      ))}
    </div>
  );
};

ResearchTrail.displayName = 'ResearchTrail';
