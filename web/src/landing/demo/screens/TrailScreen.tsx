/**
 * Réplica apresentacional da TimelinePage (src/pages/TimelinePage.tsx).
 *
 * A trilha real ainda não existe como organismo: o markup está dentro da página, acoplado a useListar,
 * useListarEtapas e useParams. Este componente copia o mesmo markup e a mesma lógica de agrupamento, mas recebe
 * tudo por props. Se a página for refatorada em organismos, este arquivo some e a landing passa a usá-los.
 */
import React, { memo, useLayoutEffect, useMemo, useRef } from 'react';
import {
  AlertTriangle,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ClipboardList,
  FileUp,
  GitBranch,
  HardHat,
  LockKeyhole,
  Sparkles,
} from 'lucide-react';
import type { TrailStage } from '../../data/demoObra';

const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const quantity = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 2 });

interface TrailNode extends TrailStage {
  title: string;
  progress: number;
  plannedQuantity: number;
  executedQuantity: number;
  budgetedValue: number;
}

interface GroupedData {
  id: string;
  name: string;
  subGroups: { id: string; name: string; nodes: TrailNode[] }[];
}

function getNodeStatusStyle(isAdiantada: boolean, isDone: boolean, isStarted: boolean, isLocked = false): string {
  if (isLocked && !isDone) return 'bg-muted text-muted-foreground border border-concrete/40';
  if (isAdiantada) return 'bg-amber-100 text-amber-900 border border-amber-300';
  if (isDone) return 'bg-emerald-100 text-emerald-800 border border-emerald-200';
  if (isStarted) return 'bg-blue-100 text-blue-800 border border-blue-200';
  return 'bg-primary-deep text-white border border-primary-deep';
}

function getNodeStatusLabel(isAdiantada: boolean, isDone: boolean, isStarted: boolean, progress: number, pendentes: string[] = []): string {
  if (pendentes.length > 0 && !isDone) return `BLOQUEADA • AGUARDA ${pendentes.join(', ')}`;
  if (isAdiantada) return 'ADIANTADA PELA IA';
  if (isDone) return 'CONCLUÍDO';
  if (isStarted) return `${progress}% MEDIDO`;
  return 'ORÇADO • SEM MEDIÇÃO';
}

function renderNodeIcon(hasDelay: boolean, isAdiantada: boolean, isLocked = false) {
  if (isLocked) return <LockKeyhole className="size-4 sm:size-5 text-concrete" />;
  if (hasDelay) return <AlertTriangle className="size-4 sm:size-5 text-warning" />;
  if (isAdiantada) return <Sparkles className="size-4 sm:size-5 text-gold-dark" />;
  return <ClipboardList className="size-4 sm:size-5 text-primary-deep" />;
}

/** Mesmo agrupamento por macroetapa/subetapa da TimelinePage, incluindo a regra da etapa adiantada. */
function groupStages(stages: TrailStage[], adiantadas: Record<string, { porEtapaId: string }>): GroupedData[] {
  const map = new Map<string, GroupedData>();
  stages.forEach((stage) => {
    const targetAtrasadaId = adiantadas[stage.id]?.porEtapaId;
    const stageAtrasadaRef = targetAtrasadaId ? stages.find((s) => s.id === targetAtrasadaId) : null;
    const effectiveEap = stageAtrasadaRef?.codigoEap || stage.codigoEap || '';
    const effectiveMacro = stageAtrasadaRef?.macroetapa || stage.macroetapa || 'GERAL';
    const parts = effectiveEap.split('.');
    const rootId = parts[0] || '1';
    const macroParts = effectiveMacro.split('›').map((s) => s.trim());
    const rootName = macroParts[0];
    const isDirectChild = parts.length <= 2;
    const subId = isDirectChild ? rootId : `${parts[0]}.${parts[1]}`;
    const subName = isDirectChild ? rootName : macroParts.length > 1 ? macroParts[1] : rootName;

    if (!map.has(rootId)) map.set(rootId, { id: rootId, name: rootName, subGroups: [] });
    const root = map.get(rootId)!;
    let sub = root.subGroups.find((s) => s.id === subId);
    if (!sub) {
      sub = { id: subId, name: subName, nodes: [] };
      root.subGroups.push(sub);
    }
    sub.nodes.push({
      ...stage,
      title: stage.nome,
      progress: Math.min(100, Math.max(0, stage.percentualExecutado)),
      plannedQuantity: stage.quantidadeOrcada,
      executedQuantity: stage.quantidadeExecutada,
      budgetedValue: stage.valorTotalOrcado,
    });
  });
  const groups = Array.from(map.values()).sort((a, b) => Number(a.id) - Number(b.id));
  groups.forEach((g) =>
    g.subGroups.sort((a, b) => {
      const pa = a.id.split('.').map(Number);
      const pb = b.id.split('.').map(Number);
      for (let i = 0; i < Math.max(pa.length, pb.length); i++) {
        if ((pa[i] || 0) !== (pb[i] || 0)) return (pa[i] || 0) - (pb[i] || 0);
      }
      return 0;
    }),
  );
  return groups;
}

export interface TrailScreenProps {
  obraDescricao: string;
  stages: TrailStage[];
  activeRootId: string | null;
  delays: Record<string, { dias: number; motivo: string }>;
  adiantadas: Record<string, { porEtapaId: string }>;
  /** Aba de macroetapa a trazer para a vista na faixa rolável de abas, e quanto do caminho já foi feito (0 a 1). */
  revealTabId?: string | null;
  revealT?: number;
  /** Etapa recém-reposicionada e quanto da entrada dela já aconteceu (0 a 1). */
  arrivingId?: string | null;
  arrivingT?: number;
}

export const TrailScreen = memo(function TrailScreen({
  obraDescricao,
  stages,
  activeRootId,
  delays,
  adiantadas,
  revealTabId = null,
  revealT = 1,
  arrivingId = null,
  arrivingT = 1,
}: TrailScreenProps) {
  const tabsRef = useRef<HTMLDivElement>(null);
  const rootGroups = useMemo(() => groupStages(stages, adiantadas), [stages, adiantadas]);
  const activeRoot = rootGroups.find((g) => g.id === activeRootId) ?? rootGroups[0];
  const activeSub = activeRoot?.subGroups[0];

  const totalBudget = stages.reduce((acc, stage) => acc + stage.valorTotalOrcado, 0);
  const completedCount = stages.filter((s) => s.percentualExecutado >= 100).length;
  const delayedCount = stages.filter((s) => Boolean(delays[s.id])).length;
  const lockedCount = stages.filter((s) => s.bloqueada).length;

  useLayoutEffect(() => {
    const container = tabsRef.current;
    if (!container) return;
    const tab = revealTabId ? container.querySelector<HTMLElement>(`[data-root="${revealTabId}"]`) : null;
    container.scrollLeft = tab ? Math.max(0, tab.offsetLeft - container.offsetLeft - 8) * revealT : 0;
  }, [revealTabId, revealT]);

  return (
    <div className="min-h-screen bg-background text-foreground font-sans flex flex-col blueprint-grid">
      <header className="bg-primary-deep text-white pt-6 border-b border-border shadow-md relative z-10">
        <div className="max-w-[1500px] mx-auto px-4 lg:px-8">
          <div className="flex items-center gap-3">
            <div className="bg-white/10 p-2 rounded-lg">
              <HardHat className="size-8 text-white" />
            </div>
            <div>
              <h1 className="text-2xl sm:text-3xl font-extrabold uppercase tracking-tight leading-none text-white">{obraDescricao}</h1>
              <p className="text-primary-soft mt-1 font-mono text-sm">
                {rootGroups.length} macroetapas • Orçamento total <span className="font-bold text-white">{money.format(totalBudget)}</span>
              </p>
            </div>
          </div>

          <div className="mt-5 flex flex-wrap items-center gap-2">
            <button
              type="button"
              className="inline-flex h-10 items-center gap-2 rounded-full bg-white/10 px-4 text-xs font-bold uppercase tracking-widest text-white transition-colors hover:bg-white/20"
            >
              <GitBranch className="size-4" /> Dependências
            </button>
            <button
              type="button"
              className="inline-flex h-10 items-center gap-2 rounded-full bg-action px-4 text-xs font-bold uppercase tracking-widest text-action-foreground shadow-action"
            >
              <FileUp className="size-4" /> Nova obra
            </button>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-4 divide-x divide-white/20 border-y border-white/20 mt-6">
            <div className="py-4 text-center" data-stat="servicos">
              <div className="font-bold text-xs tracking-widest text-primary-soft uppercase">
                <span className="text-xl sm:text-2xl text-white mr-2">{stages.length}</span>SERVIÇOS
              </div>
            </div>
            <div className="py-4 text-center">
              <div className="font-bold text-xs tracking-widest text-primary-soft uppercase">
                <span className="text-xl sm:text-2xl text-white mr-2">{completedCount}</span>CONCLUÍDOS
              </div>
            </div>
            <div className="py-4 text-center" data-stat="alertas">
              <div className="font-bold text-xs tracking-widest text-warning uppercase">
                <span className="text-xl sm:text-2xl mr-2">{delayedCount}</span>ALERTA CRÍTICO
              </div>
            </div>
            <div className="py-4 text-center">
              <div className="font-bold text-xs tracking-widest text-primary-soft uppercase">
                <span className="text-xl sm:text-2xl text-white mr-2">{lockedCount}</span>BLOQUEADAS
              </div>
            </div>
          </div>

          <div className="relative mt-6 flex items-end border-b border-primary-deep">
            <div className="absolute left-0 bottom-0 z-10 h-14 w-16 bg-gradient-to-r from-primary-deep via-primary-deep/80 to-transparent flex items-center justify-start px-2 pointer-events-none">
              <span className="size-9 rounded-full bg-primary text-white shadow-md flex items-center justify-center">
                <ChevronLeft className="size-6" />
              </span>
            </div>
            <div ref={tabsRef} className="flex gap-2 overflow-x-hidden pb-0 mx-14 items-end w-full">
              {rootGroups.map((group) => {
                const isActive = activeRoot?.id === group.id;
                return (
                  <button
                    key={group.id}
                    type="button"
                    data-root={group.id}
                    className={`shrink-0 px-5 py-4 rounded-t-xl font-bold text-sm whitespace-nowrap border-t-4 transition-all hover:bg-white/10 ${isActive ? 'bg-white text-primary-deep border-orange-500 shadow-sm' : 'bg-white/5 text-white/70 border-transparent'}`}
                  >
                    {group.id}.0.0 {group.name.toUpperCase()}
                  </button>
                );
              })}
            </div>
            <div className="absolute right-0 bottom-0 z-10 h-14 w-16 bg-gradient-to-l from-primary-deep via-primary-deep/80 to-transparent flex items-center justify-end px-2 pointer-events-none">
              <span className="size-9 rounded-full bg-primary text-white shadow-md flex items-center justify-center">
                <ChevronRight className="size-6" />
              </span>
            </div>
          </div>
        </div>
      </header>

      <main className="flex-1 w-full max-w-[1500px] mx-auto grid grid-cols-1 lg:grid-cols-[350px_1fr] gap-8 p-4 lg:p-8 relative z-0">
        <aside className="bg-card rounded-2xl shadow-sm border border-border p-6 self-start sticky top-8 hidden lg:block">
          <p className="text-[10px] font-extrabold text-primary tracking-widest uppercase mb-1">
            MACROETAPA {rootGroups.findIndex((g) => g.id === activeRoot?.id) + 1} DE {rootGroups.length}
          </p>
          <h2 className="text-xl font-extrabold uppercase leading-tight text-foreground">{activeRoot?.name}</h2>
          <p className="text-sm font-medium text-muted-foreground mt-1 mb-8">{activeRoot?.subGroups.length} grupos de serviços nesta etapa</p>
          <div className="relative pl-6 border-l-2 border-muted space-y-6">
            {activeRoot?.subGroups.map((sub, i) => {
              const isActive = activeSub?.id === sub.id;
              return (
                <div key={sub.id} className="relative cursor-pointer group">
                  <div
                    className={`absolute -left-[37px] top-1 w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors shadow-sm border-2 ${isActive ? 'bg-primary border-primary text-white scale-110' : 'bg-background border-border text-muted-foreground group-hover:border-primary/50'}`}
                  >
                    {i + 1}
                  </div>
                  <div className={`p-3 rounded-xl transition-colors ${isActive ? 'bg-primary/5 border border-primary/20' : 'border border-transparent group-hover:bg-muted/50'}`}>
                    <p className="text-[10px] font-extrabold text-muted-foreground tracking-widest">{sub.id}.0</p>
                    <h3 className={`font-bold text-sm leading-snug mt-1 ${isActive ? 'text-primary' : 'text-foreground'}`}>{sub.name}</h3>
                    <p className="text-xs font-medium text-muted-foreground mt-1">{sub.nodes.length} serviços</p>
                  </div>
                </div>
              );
            })}
          </div>
        </aside>

        <section className="flex flex-col gap-6">
          <div className="mb-8">
            <div className="text-[10px] font-extrabold text-action tracking-widest uppercase mb-1">NÍVEL DETALHADO • {activeSub?.id}.0</div>
            <h2 className="text-2xl sm:text-3xl font-extrabold uppercase leading-tight text-foreground">{activeSub?.name}</h2>
          </div>

          <div className="relative mt-8 mb-16 w-full max-w-4xl mx-auto">
            <div className="absolute left-1/2 top-4 bottom-4 w-0 border-l-2 border-dashed border-border -translate-x-1/2 z-0"></div>
            <div className="space-y-16">
              {activeSub?.nodes.map((node, index) => {
                const isDone = node.progress >= 100;
                const isStarted = node.progress > 0 && !isDone;
                const isLeft = index % 2 === 0;
                const delay = delays[node.id];
                const adiantadaInfo = adiantadas[node.id];
                const pendentes = node.bloqueada
                  ? node.predecessoras.filter((p) => !p.satisfeita && p.obrigatoria !== false).map((p) => p.codigoEap ?? p.nome ?? '')
                  : [];
                const isLocked = pendentes.length > 0 && !isDone;
                const arriving = node.id === arrivingId && arrivingT < 1;
                const arrivingStyle: React.CSSProperties | undefined = arriving
                  ? { maxHeight: `${arrivingT * 320}px`, opacity: arrivingT, marginTop: `${arrivingT * 4}rem`, overflow: 'hidden' }
                  : undefined;

                return (
                  <div
                    key={node.id}
                    data-node={node.codigoEap}
                    style={arrivingStyle}
                    className={`flex w-full items-start ${isLeft ? 'flex-row' : 'flex-row-reverse'}`}
                  >
                    <div className={`w-1/2 flex relative ${isLeft ? 'justify-end pr-8 sm:pr-12' : 'justify-start pl-8 sm:pl-12'}`}>
                      <div className={`absolute top-6 w-8 sm:w-12 border-t-2 border-dashed border-border z-0 ${isLeft ? 'right-0' : 'left-0'}`}></div>
                      <div className={`flex flex-col relative z-10 w-full max-w-[320px] ${isLeft ? 'items-end text-right' : 'items-start text-left'}`}>
                        <div
                          data-pill
                          className={`inline-flex items-center gap-2 px-4 py-1.5 rounded-full text-[10px] font-extrabold tracking-widest uppercase shadow-sm cursor-pointer hover:opacity-90 mb-3 ${getNodeStatusStyle(Boolean(adiantadaInfo), isDone, isStarted, isLocked)}`}
                        >
                          {isLocked && <LockKeyhole className="size-3" />}
                          {getNodeStatusLabel(Boolean(adiantadaInfo), isDone, isStarted, node.progress, isLocked ? pendentes : [])}
                          <ChevronDown className="size-3 ml-1 opacity-50" />
                        </div>

                        <h4 className="font-extrabold text-sm sm:text-base text-foreground uppercase leading-snug">{node.title}</h4>

                        {delay && (
                          <div
                            data-delay
                            className="mt-2 inline-flex items-center gap-1.5 px-3 py-1 rounded-xl bg-warning/15 border border-warning/30 text-warning-dark text-xs font-bold"
                          >
                            <AlertTriangle className="size-3.5 shrink-0 text-warning" />
                            Atraso: {delay.dias}d • {delay.motivo}
                          </div>
                        )}

                        {adiantadaInfo && (
                          <div className="mt-2 inline-flex items-center gap-1.5 px-3 py-1 rounded-xl bg-gold/15 border border-gold/40 text-gold-dark text-xs font-bold shadow-sm">
                            <Sparkles className="size-3.5 shrink-0 text-gold-dark" />
                            Adiantada via IA para compensar atraso
                          </div>
                        )}

                        <p className="font-mono text-[9px] sm:text-[10px] text-muted-foreground mt-2 uppercase font-bold">
                          {node.progress}% MEDIDO • {quantity.format(node.executedQuantity)} {node.unidadeOrcamento} DE{' '}
                          {quantity.format(node.plannedQuantity)} {node.unidadeOrcamento}
                        </p>

                        <div className={`flex flex-wrap items-center gap-2 sm:gap-4 mt-3 text-[9px] sm:text-[10px] font-mono text-muted-foreground ${isLeft ? 'justify-end' : 'justify-start'}`}>
                          <span className="font-bold text-foreground">{node.codigoEap}</span>
                          <span>Unitário {money.format(node.valorUnitarioOrcado)}</span>
                          <span className="font-bold text-primary-deep text-xs">{money.format(node.budgetedValue)}</span>
                        </div>

                        <button
                          type="button"
                          data-demo="indicar-atraso"
                          className="mt-3 inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-primary/25 bg-primary/5 hover:bg-primary/10 text-primary text-xs font-bold transition-all active:scale-95 shadow-sm"
                          title="Indicar atraso e consultar opções de adiantamento com IA"
                        >
                          <Sparkles className="size-3.5 text-gold-dark" />
                          Indicar Atraso & IA
                        </button>
                      </div>
                    </div>

                    <div className="relative flex justify-center shrink-0 w-0 z-10">
                      <span
                        className={`absolute top-0 -translate-y-2 grid place-items-center w-12 h-12 sm:w-14 sm:h-14 bg-background border-[6px] ${adiantadaInfo ? 'border-gold/50 shadow-md ring-2 ring-gold/20' : 'border-muted/30'} rounded-full shadow-sm z-10`}
                      >
                        <span className="w-8 h-8 sm:w-10 sm:h-10 rounded-full border border-border bg-white flex items-center justify-center">
                          {renderNodeIcon(Boolean(delay), Boolean(adiantadaInfo), isLocked)}
                        </span>
                      </span>
                    </div>

                    <div className="w-1/2"></div>
                  </div>
                );
              })}
            </div>
          </div>
        </section>
      </main>

      <div className="fixed bottom-6 right-5 z-30">
        <span className="size-12 rounded-full bg-primary text-white shadow-xl flex items-center justify-center">
          <HardHat className="size-6" />
        </span>
      </div>
    </div>
  );
});
