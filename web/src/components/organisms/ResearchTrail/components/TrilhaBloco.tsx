import React from 'react';
import { TactileNode } from '@/components/atoms/TactileNode';
import { SecaoPesquisaNode } from '@/components/molecules/SecaoPesquisaNode/SecaoPesquisaNode';
import { SectionBanner, type SectionBannerStatLabels } from '@/components/molecules/SectionBanner';
import type { SecaoPesquisa } from '@/types/thesisflow';
import { estadoDaSecao, formatPercentual, type BlocoTrilha } from '@/utils/thesisflow';

const ALTURA_LINHA = 220;
const COLUNAS = [50, 74, 50, 26];

const ROTULOS_SECOES: SectionBannerStatLabels = {
  total: 'SEÇÕES',
  completed: 'CONCLUÍDAS',
  criticalSingular: 'BLOQUEADA',
  criticalPlural: 'BLOQUEADAS',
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

export interface TrilhaBlocoProps {
  grupo: BlocoTrilha;
  adiantaveis: ReadonlySet<string>;
  selectedSecaoId?: string | null;
  onSelectSecao?: (secao: SecaoPesquisa) => void;
  marcoFinal?: { concluido: boolean };
}

export const TrilhaBloco: React.FC<TrilhaBlocoProps> = ({ grupo, adiantaveis, selectedSecaoId, onSelectSecao, marcoFinal }) => {
  const { bloco, secoes } = grupo;
  const totalNos = secoes.length + (marcoFinal ? 1 : 0);
  const pontos = Array.from({ length: totalNos }, (_, indice) => posicao(indice));
  const primeiraAberta = secoes.findIndex((secao) => secao.percentualAtual < 100);
  const ateOndeConcluiu = primeiraAberta === -1 ? secoes.length : primeiraAberta;
  const altura = Math.max(totalNos, 1) * ALTURA_LINHA;
  const concluidas = secoes.filter((secao) => secao.percentualAtual >= 100).length;
  const bloqueadas = secoes.filter((secao) => estadoDaSecao(secao, adiantaveis) === 'locked').length;

  return (
    <section aria-label={bloco ? `Bloco ${bloco.codigo}: ${bloco.nome}` : 'Seções sem bloco'} className="space-y-4">
      <SectionBanner
        tag={bloco ? `${bloco.codigo} · ${formatPercentual(bloco.progressoConsolidado)} CONSOLIDADO` : 'SEÇÕES AVULSAS'}
        title={bloco ? bloco.nome : 'Sem bloco'}
        description={bloco ? (bloco.ementa ?? '') : 'Seções ainda não associadas a um bloco do trabalho.'}
        stats={{ totalServices: secoes.length, completedServices: concluidas, criticalAlerts: bloqueadas }}
        statLabels={ROTULOS_SECOES}
      />

      {secoes.length === 0 ? (
        <p role="status" className="rounded-xl border border-dashed border-border bg-card/80 p-6 text-center text-sm font-bold text-muted-foreground">
          Nenhuma seção neste bloco ainda.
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

          {secoes.map((secao, indice) => (
            <SecaoPesquisaNode
              key={secao.id}
              secao={secao}
              estado={estadoDaSecao(secao, adiantaveis)}
              isSelected={selectedSecaoId === secao.id}
              onSelect={onSelectSecao}
              style={{ left: `${pontos[indice].x}%`, top: `${pontos[indice].y}px` }}
            />
          ))}

          {marcoFinal && (
            <div
              className="absolute z-10 flex -translate-x-1/2 -translate-y-1/2 flex-col items-center gap-3"
              style={{ left: `${pontos[secoes.length].x}%`, top: `${pontos[secoes.length].y}px` }}
              data-marco-final
            >
              <TactileNode status="milestone" isPulsing={false} progress={marcoFinal.concluido ? 100 : 0} ariaLabel="Marco final: defesa do trabalho" />
              <span className="font-mono text-xs font-bold uppercase tracking-widest text-action-deep">
                {marcoFinal.concluido ? 'Pronto para a defesa' : 'Defesa'}
              </span>
            </div>
          )}
        </div>
      )}
    </section>
  );
};

TrilhaBloco.displayName = 'TrilhaBloco';
