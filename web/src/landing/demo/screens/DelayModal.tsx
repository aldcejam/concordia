/**
 * Réplica apresentacional do SugestaoAtrasoModal (src/components/molecules/SugestaoAtrasoModal).
 *
 * O componente real guarda o formulário em estado interno e chama `api.post` por conta própria, então não dá
 * para colocá-lo em "analisando" ou "com resultado" a partir de props. Este arquivo copia o markup e expõe as
 * fases como props; se o modal real virar controlado (fase e resultado vindos de fora), esta cópia some.
 */
import { memo } from 'react';
import { AlertTriangle, Bot, CheckCircle2, Loader2, Sparkles, X } from 'lucide-react';
import type { AnaliseAtrasoResult } from '@/components/molecules/SugestaoAtrasoModal';
import { cn } from '@/utils/cn';

export type DelayModalPhase = 'form' | 'loading' | 'result';

export interface DelayModalProps {
  etapa: { nome: string; codigoEap?: string };
  phase: DelayModalPhase;
  motivo: string;
  dias: string;
  focused: 'motivo' | 'dias' | null;
  resultado: AnaliseAtrasoResult;
}

const fieldFocus = 'ring-2 ring-primary border-primary';

export const DelayModal = memo(function DelayModal({ etapa, phase, motivo, dias, focused, resultado }: DelayModalProps) {
  const isLoading = phase === 'loading';

  return (
    <div role="dialog" aria-modal="true" aria-labelledby="modal-title" className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <div className="relative flex w-full max-w-2xl max-h-[calc(100dvh-2rem)] flex-col bg-card border border-border rounded-2xl shadow-2xl overflow-hidden text-foreground">
        <div className="flex shrink-0 items-start justify-between gap-4 border-b border-border px-6 pt-6 pb-4 sm:px-8 sm:pt-8">
          <div className="flex items-center gap-3">
            <div className="size-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center shadow-sm">
              <Bot className="size-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 id="modal-title" className="text-lg font-extrabold text-foreground">
                  Reprogramação de etapas
                </h3>
                <span className="inline-flex items-center gap-1 text-[10px] font-bold px-2 py-0.5 rounded-full bg-gold/15 text-gold-dark border border-gold/30">
                  <Sparkles className="size-3" /> Análise do cronograma
                </span>
              </div>
              <p className="text-xs text-muted-foreground mt-0.5">
                Etapa:{' '}
                <strong className="text-foreground">
                  {etapa.codigoEap ? `${etapa.codigoEap} • ` : ''}
                  {etapa.nome}
                </strong>
              </p>
            </div>
          </div>
          <span className="size-8 rounded-lg flex items-center justify-center text-muted-foreground" aria-hidden>
            <X className="size-5" />
          </span>
        </div>

        {phase !== 'result' ? (
          <form className="flex min-h-0 flex-1 flex-col" onSubmit={(event) => event.preventDefault()}>
            <div className="min-h-0 flex-1 space-y-5 overflow-y-auto px-6 pt-6 pb-2 sm:px-8">
              <div className="bg-warning/10 border border-warning/30 rounded-xl p-4 flex items-start gap-3 text-warning-dark">
                <AlertTriangle className="size-5 shrink-0 text-warning mt-0.5" />
                <div className="text-xs leading-relaxed text-foreground">
                  <strong className="block font-bold mb-1 text-warning">Indicar Atraso na Etapa:</strong> Informe os detalhes do atraso ocorrido. O
                  sistema analisará o cronograma e as dependências cadastradas para sugerir candidatas ao adiantamento ou à execução em paralelo.
                </div>
              </div>

              <div>
                <label htmlFor="motivo" className="block text-xs font-bold uppercase tracking-wider text-muted-foreground mb-1.5">
                  Motivo do Atraso
                </label>
                <textarea
                  id="motivo"
                  rows={3}
                  value={motivo}
                  readOnly
                  className={cn(
                    'w-full text-sm rounded-xl border border-border bg-background px-3 py-2 text-foreground focus:outline-none shadow-sm',
                    focused === 'motivo' && fieldFocus,
                  )}
                />
              </div>

              <div>
                <label htmlFor="diasAtraso" className="block text-xs font-bold uppercase tracking-wider text-muted-foreground mb-1.5">
                  Dias Estimados de Atraso
                </label>
                <div className="flex items-center gap-3">
                  <input
                    id="diasAtraso"
                    type="text"
                    value={dias}
                    readOnly
                    className={cn(
                      'w-32 text-sm rounded-xl border border-border bg-background px-3 py-2 font-mono font-bold text-foreground focus:outline-none shadow-sm',
                      focused === 'dias' && fieldFocus,
                    )}
                  />
                  <span className="text-xs font-medium text-muted-foreground">dias corridos</span>
                </div>
              </div>
            </div>

            <div className="flex shrink-0 justify-end gap-3 border-t border-border px-6 pt-3 pb-6 sm:px-8 sm:pb-8">
              <button type="button" disabled={isLoading} className="px-4 py-2 rounded-xl text-xs font-bold text-muted-foreground hover:bg-muted transition-colors">
                Cancelar
              </button>
              <button
                type="submit"
                disabled={isLoading}
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-primary text-white text-xs font-bold shadow-md hover:bg-primary-soft transition-all active:scale-95 disabled:opacity-50"
              >
                {isLoading ? (
                  <>
                    <Loader2 className="size-4 animate-spin" />
                    Analisando cronograma...
                  </>
                ) : (
                  <>
                    <Sparkles className="size-4" />
                    Buscar opções de adiantamento
                  </>
                )}
              </button>
            </div>
          </form>
        ) : (
          <div className="flex min-h-0 flex-1 flex-col">
            <div data-demo="modal-body" className="min-h-0 flex-1 space-y-6 overflow-y-auto px-6 pt-6 pb-4 sm:px-8">
              <div className="rounded-xl border border-primary/20 bg-primary/5 p-4 flex items-center justify-between">
                <div>
                  <p className="text-[10px] font-extrabold uppercase tracking-wider text-primary">Diagnóstico de Atraso</p>
                  <p className="text-sm font-bold text-foreground mt-0.5">
                    {resultado.etapaAtrasadaCodigo ? `${resultado.etapaAtrasadaCodigo} — ` : ''}
                    {resultado.etapaAtrasadaNome}
                  </p>
                  <p className="text-xs text-muted-foreground mt-1">
                    Impacto informado: <strong className="text-danger">{resultado.diasAtraso} dias</strong> • {resultado.motivo}
                  </p>
                </div>
                <CheckCircle2 className="size-6 text-primary shrink-0" />
              </div>

              {resultado.mensagem && (
                <div className="rounded-xl border border-primary/20 bg-primary/5 p-3.5 text-xs text-muted-foreground leading-relaxed flex items-start gap-2.5">
                  <Sparkles className="size-4 text-primary shrink-0 mt-0.5" />
                  <div>
                    <strong className="text-foreground font-semibold block mb-0.5">Parecer da análise:</strong>
                    {resultado.mensagem}
                  </div>
                </div>
              )}

              <div>
                <div className="flex items-center justify-between mb-3">
                  <h4 className="text-xs font-extrabold uppercase tracking-wider text-foreground">
                    Opções de Etapas para Adiantamento ({resultado.sugestoes.length})
                  </h4>
                  <span className="text-[10px] text-muted-foreground">Sugestões do Concordia</span>
                </div>
                <div className="space-y-3">
                  {resultado.sugestoes.map((sugestao, idx) => (
                    <div
                      key={sugestao.etapaId || idx}
                      data-demo={`sugestao-${idx}`}
                      className="p-4 rounded-xl border border-border bg-background shadow-sm hover:border-primary/40 transition-all"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div>
                          <span className="inline-block text-[10px] font-mono font-extrabold uppercase px-2 py-0.5 rounded bg-gold/15 text-gold-dark mb-1">
                            {sugestao.codigoEap || `Opção ${idx + 1}`}
                          </span>
                          <h5 className="text-sm font-bold text-foreground leading-snug">{sugestao.nome}</h5>
                        </div>
                      </div>
                      <div className="mt-2.5 pt-2.5 border-t border-border/60 text-xs leading-relaxed text-muted-foreground">
                        <strong className="text-primary font-semibold block mb-0.5">💡 Justificativa da sugestão:</strong>
                        {sugestao.justificativa}
                      </div>
                      <div className="mt-3 pt-2.5 border-t border-border/60 flex items-center justify-between gap-3">
                        <span className="text-[11px] font-semibold text-muted-foreground">Posicionar logo após o atraso</span>
                        <button
                          type="button"
                          data-demo={`adiantar-${idx}`}
                          className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-primary text-white text-xs font-bold shadow hover:bg-primary-soft transition-all active:scale-95 cursor-pointer"
                        >
                          <Sparkles className="size-3.5" />
                          Adiantar esta Etapa
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>

            <div className="flex shrink-0 justify-between items-center border-t border-border px-6 pt-4 pb-6 sm:px-8 sm:pb-8">
              <span className="text-xs font-bold text-primary">← Realizar Nova Análise</span>
              <span className="px-5 py-2 rounded-xl bg-primary text-white text-xs font-bold shadow-md">Concluir</span>
            </div>
          </div>
        )}
      </div>
    </div>
  );
});
