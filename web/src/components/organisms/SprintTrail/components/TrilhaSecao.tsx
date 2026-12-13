import React from 'react';
import { TactileNode } from '@/components/atoms/TactileNode';
import { BacklogItemNode } from '@/components/molecules/BacklogItemNode/BacklogItemNode';
import { SectionBanner, type SectionBannerStatLabels } from '@/components/molecules/SectionBanner';
import type { BacklogItem } from '@/types/devflow';
import { estadoDoItem, formatPercentual, type SecaoTrilha } from '@/utils/devflow';

const ALTURA_LINHA = 210;
const COLUNAS = [50, 74, 50, 26];

const ROTULOS_BACKLOG: SectionBannerStatLabels = {
  total: 'ITENS',
  completed: 'CONCLUÍDOS',
  criticalSingular: 'BLOQUEADO',
  criticalPlural: 'BLOQUEADOS',
};

const posicao = (indice: number) => ({ x: COLUNAS[indice % COLUNAS.length], y: ALTURA_LINHA / 2 + indice * ALTURA_LINHA });

function caminho(pontos: { x: number; y: number }[]): string {
  return pontos.reduce((atual, ponto, indice) => {
    if (indice === 0) return `M ${ponto.x} ${ponto.y}`;
    const anterior = pontos[indice - 1];
    const meio = (anterior.y + ponto.y) / 2;
    return `${atual} C ${anterior.x} ${meio}, ${ponto.x} ${meio}, ${ponto.x} ${ponto.y}`;
  }, '');
}

export interface TrilhaSecaoProps {
  secao: SecaoTrilha;
  adiantaveis: ReadonlySet<string>;
  selectedItemId?: string | null;
  onSelectItem?: (item: BacklogItem) => void;
  marcoFinal?: { concluido: boolean };
}

export const TrilhaSecao: React.FC<TrilhaSecaoProps> = ({ secao, adiantaveis, selectedItemId, onSelectItem, marcoFinal }) => {
  const { epico, itens } = secao;
  const totalNos = itens.length + (marcoFinal ? 1 : 0);
  const pontos = Array.from({ length: totalNos }, (_, indice) => posicao(indice));
  const concluidosSeguidos = itens.findIndex((item) => item.percentualAtual < 100);
  const ateOndeConcluiu = concluidosSeguidos === -1 ? itens.length : concluidosSeguidos;
  const altura = Math.max(totalNos, 1) * ALTURA_LINHA;
  const concluidos = itens.filter((item) => item.percentualAtual >= 100).length;
  const bloqueados = itens.filter((item) => estadoDoItem(item, adiantaveis) === 'locked').length;

  return (
    <section aria-label={epico ? `Épico ${epico.chave}: ${epico.nome}` : 'Itens sem épico'} className="space-y-4">
      <SectionBanner
        tag={epico ? `${epico.chave} · ${formatPercentual(epico.progressoConsolidado)} CONSOLIDADO` : 'BACKLOG'}
        title={epico ? epico.nome : 'Sem épico'}
        description={epico ? (epico.objetivo ?? '') : 'Itens ainda não associados a um épico.'}
        stats={{ totalServices: itens.length, completedServices: concluidos, criticalAlerts: bloqueados }}
        statLabels={ROTULOS_BACKLOG}
      />

      {itens.length === 0 ? (
        <p role="status" className="rounded-xl border border-dashed border-border bg-card/80 p-6 text-center text-sm font-bold text-muted-foreground">
          Nenhum item neste épico ainda.
        </p>
      ) : (
        <div className="relative mx-auto max-w-2xl" style={{ height: `${altura}px` }}>
          <svg className="pointer-events-none absolute inset-0 h-full w-full" viewBox={`0 0 100 ${altura}`} preserveAspectRatio="none" aria-hidden="true">
            {pontos.length > 1 && (
              <path d={caminho(pontos)} fill="none" stroke="var(--border)" strokeWidth="8" strokeLinecap="round" strokeDasharray="3 14" vectorEffect="non-scaling-stroke" />
            )}
            {ateOndeConcluiu > 1 && (
              <path d={caminho(pontos.slice(0, ateOndeConcluiu))} fill="none" stroke="var(--primary)" strokeWidth="8" strokeLinecap="round" vectorEffect="non-scaling-stroke" />
            )}
          </svg>

          {itens.map((item, indice) => (
            <BacklogItemNode
              key={item.id}
              item={item}
              estado={estadoDoItem(item, adiantaveis)}
              isSelected={selectedItemId === item.id}
              onSelect={onSelectItem}
              style={{ left: `${pontos[indice].x}%`, top: `${pontos[indice].y}px` }}
            />
          ))}

          {marcoFinal && (
            <div
              className="absolute z-10 flex -translate-x-1/2 -translate-y-1/2 flex-col items-center gap-3"
              style={{ left: `${pontos[itens.length].x}%`, top: `${pontos[itens.length].y}px` }}
              data-marco-final
            >
              <TactileNode status="milestone" isPulsing={false} progress={marcoFinal.concluido ? 100 : 0} ariaLabel="Marco final do sprint" />
              <span className="font-mono text-xs font-bold uppercase tracking-widest text-action-deep">
                {marcoFinal.concluido ? 'Sprint concluído' : 'Fim do sprint'}
              </span>
            </div>
          )}
        </div>
      )}
    </section>
  );
};

TrilhaSecao.displayName = 'TrilhaSecao';
