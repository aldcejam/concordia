import React, { useState } from 'react';
import { AlertTriangle, Bot, CheckCircle2, Loader2, Sparkles, X, Info } from 'lucide-react';
import { api } from '@/services/api';
import { problemMessage } from '@/services/apiProblem';

export interface SugestaoItem {
  etapaId: string;
  codigoEap: string;
  nome: string;
  justificativa: string;
}

export interface AnaliseAtrasoResult {
  etapaAtrasadaId: string;
  etapaAtrasadaCodigo: string;
  etapaAtrasadaNome: string;
  motivo: string;
  diasAtraso: number;
  mensagem?: string;
  sugestoes: SugestaoItem[];
}

export interface SugestaoAtrasoTextos {
  titulo: string;
  entidade: string;
  secaoOpcoes: string;
  acaoAdiantar: string;
  motivoInicial: string;
}

const TEXTOS_OBRA: SugestaoAtrasoTextos = {
  titulo: 'Reprogramação de etapas',
  entidade: 'Etapa',
  secaoOpcoes: 'Opções de Etapas para Adiantamento',
  acaoAdiantar: 'Adiantar esta Etapa',
  motivoInicial: 'Atraso no fornecimento de insumos e condições climáticas adversas',
};

export interface SugestaoAtrasoModalProps {
  isOpen: boolean;
  onClose: () => void;
  etapa: {
    id: string;
    nome: string;
    codigoEap?: string;
  } | null;
  obraId: string;
  onSuccess?: (resultado: AnaliseAtrasoResult) => void;
  onEscolherEtapa?: (sugestao: SugestaoItem, resultado: AnaliseAtrasoResult) => void;
  analisar?: (entrada: { id: string; motivo: string; diasAtraso: number }) => Promise<AnaliseAtrasoResult>;
  textos?: Partial<SugestaoAtrasoTextos>;
}

export const SugestaoAtrasoModal: React.FC<SugestaoAtrasoModalProps> = ({
  isOpen,
  onClose,
  etapa,
  obraId,
  onSuccess,
  onEscolherEtapa,
  analisar,
  textos,
}) => {
  const t = { ...TEXTOS_OBRA, ...textos };
  const [motivo, setMotivo] = useState(t.motivoInicial);
  const [diasAtraso, setDiasAtraso] = useState<number>(5);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [resultado, setResultado] = useState<AnaliseAtrasoResult | null>(null);

  if (!isOpen || !etapa) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!motivo.trim() || diasAtraso <= 0) {
      setError('Por favor, informe o motivo e a quantidade de dias de atraso.');
      return;
    }

    setIsLoading(true);
    setError(null);

    try {
      const data = analisar
        ? await analisar({ id: etapa.id, motivo, diasAtraso })
        : await api.post<AnaliseAtrasoResult>(`/obras/${obraId}/analise-atraso`, {
            etapaId: etapa.id,
            motivo,
            diasAtraso,
          });
      setResultado(data);
      onSuccess?.(data);
    } catch (err: unknown) {
      const msg = problemMessage(err, 'Falha ao consultar sugestões de adiantamento');
      setError(msg);
    } finally {
      setIsLoading(false);
    }
  };

  const handleReset = () => {
    setResultado(null);
    setError(null);
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 animate-in fade-in duration-200"
    >
      <div className="relative flex w-full max-w-2xl max-h-[calc(100dvh-2rem)] flex-col bg-card border border-border rounded-2xl shadow-2xl overflow-hidden text-foreground">
        {/* Header */}
        <div className="flex shrink-0 items-start justify-between gap-4 border-b border-border px-6 pt-6 pb-4 sm:px-8 sm:pt-8">
          <div className="flex items-center gap-3">
            <div className="size-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center shadow-sm">
              <Bot className="size-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 id="modal-title" className="text-lg font-extrabold text-foreground">
                  {t.titulo}
                </h3>
                <span className="inline-flex items-center gap-1 text-[10px] font-bold px-2 py-0.5 rounded-full bg-gold/15 text-gold-dark border border-gold/30">
                  <Sparkles className="size-3" /> Análise do cronograma
                </span>
              </div>
              <p className="text-xs text-muted-foreground mt-0.5">
                {t.entidade}: <strong className="text-foreground">{etapa.codigoEap ? `${etapa.codigoEap} • ` : ''}{etapa.nome}</strong>
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="size-8 rounded-lg flex items-center justify-center text-muted-foreground hover:text-foreground hover:bg-muted transition-colors"
            aria-label="Fechar modal"
          >
            <X className="size-5" />
          </button>
        </div>

        {/* Content */}
        {!resultado ? (
          <form onSubmit={handleSubmit} className="flex min-h-0 flex-1 flex-col">
            <div className="min-h-0 flex-1 space-y-5 overflow-y-auto px-6 pt-6 pb-2 sm:px-8">
            <div className="bg-warning/10 border border-warning/30 rounded-xl p-4 flex items-start gap-3 text-warning-dark">
              <AlertTriangle className="size-5 shrink-0 text-warning mt-0.5" />
              <div className="text-xs leading-relaxed text-foreground">
                <strong className="block font-bold mb-1 text-warning">Indicar Atraso {t.entidade === 'Etapa' ? 'na Etapa' : `no ${t.entidade}`}:</strong>{' '}
                Informe os detalhes do atraso ocorrido. O sistema analisará o cronograma e as dependências cadastradas
                para sugerir candidatas ao adiantamento ou à execução em paralelo.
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
                onChange={(e) => setMotivo(e.target.value)}
                placeholder="Ex: Atraso no fornecimento de insumos, chuvas fortes, indisponibilidade de equipe..."
                className="w-full text-sm rounded-xl border border-border bg-background px-3 py-2 text-foreground focus:outline-none focus:ring-2 focus:ring-primary shadow-sm"
                required
              />
            </div>

            <div>
              <label htmlFor="diasAtraso" className="block text-xs font-bold uppercase tracking-wider text-muted-foreground mb-1.5">
                Dias Estimados de Atraso
              </label>
              <div className="flex items-center gap-3">
                <input
                  id="diasAtraso"
                  type="number"
                  min="1"
                  max="365"
                  value={diasAtraso}
                  onChange={(e) => setDiasAtraso(Number(e.target.value))}
                  className="w-32 text-sm rounded-xl border border-border bg-background px-3 py-2 font-mono font-bold text-foreground focus:outline-none focus:ring-2 focus:ring-primary shadow-sm"
                  required
                />
                <span className="text-xs font-medium text-muted-foreground">dias corridos</span>
              </div>
            </div>

            {error && (
              <div className="text-xs text-danger bg-danger/10 border border-danger/20 rounded-xl p-3">
                {error}
              </div>
            )}
            </div>

            <div className="flex shrink-0 justify-end gap-3 border-t border-border px-6 pt-3 pb-6 sm:px-8 sm:pb-8">
              <button
                type="button"
                onClick={onClose}
                disabled={isLoading}
                className="px-4 py-2 rounded-xl text-xs font-bold text-muted-foreground hover:bg-muted transition-colors"
              >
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
            <div className="min-h-0 flex-1 space-y-6 overflow-y-auto px-6 pt-6 pb-4 sm:px-8">
            {/* Summary card */}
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

            {/* AI opinion / message */}
            {resultado.mensagem && (
              <div className="rounded-xl border border-primary/20 bg-primary/5 p-3.5 text-xs text-muted-foreground leading-relaxed flex items-start gap-2.5">
                <Sparkles className="size-4 text-primary shrink-0 mt-0.5" />
                <div>
                  <strong className="text-foreground font-semibold block mb-0.5">Parecer da análise:</strong>
                  {resultado.mensagem}
                </div>
              </div>
            )}

            {/* Suggestions list or empty notice */}
            <div>
              <div className="flex items-center justify-between mb-3">
                <h4 className="text-xs font-extrabold uppercase tracking-wider text-foreground">
                  {t.secaoOpcoes} ({resultado.sugestoes.length})
                </h4>
                <span className="text-[10px] text-muted-foreground">Sugestões do Concordia</span>
              </div>

              {resultado.sugestoes.length === 0 ? (
                <div className="p-6 rounded-xl border border-dashed border-border bg-muted/20 text-center">
                  <div className="size-10 rounded-full bg-warning/15 text-warning flex items-center justify-center mx-auto mb-2.5">
                    <Info className="size-5" />
                  </div>
                  <h5 className="text-sm font-bold text-foreground">
                    Nenhuma etapa viável para adiantamento
                  </h5>
                  <p className="text-xs text-muted-foreground mt-2 max-w-md mx-auto leading-relaxed">
                    {resultado.mensagem ||
                      'A inteligência artificial analisou o cronograma e concluiu que não há etapas passíveis de adiantamento com segurança técnica para compensar este atraso.'}
                  </p>
                </div>
              ) : (
                <div className="space-y-3">
                  {resultado.sugestoes.map((sugestao, idx) => (
                    <div
                      key={sugestao.etapaId || idx}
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
                        <span className="text-[11px] font-semibold text-muted-foreground">
                          Posicionar logo após o atraso
                        </span>
                        <button
                          type="button"
                          onClick={() => {
                            onEscolherEtapa?.(sugestao, resultado);
                            onClose();
                          }}
                          className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-primary text-white text-xs font-bold shadow hover:bg-primary-soft transition-all active:scale-95 cursor-pointer"
                          title={`Adiantar ${sugestao.nome} para logo após a etapa atrasada`}
                        >
                          <Sparkles className="size-3.5" />
                          {t.acaoAdiantar}
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            </div>

            {/* Footer */}
            <div className="flex shrink-0 justify-between items-center border-t border-border px-6 pt-4 pb-6 sm:px-8 sm:pb-8">
              <button
                type="button"
                onClick={handleReset}
                className="text-xs font-bold text-primary hover:underline cursor-pointer"
              >
                ← Realizar Nova Análise
              </button>
              <button
                type="button"
                onClick={onClose}
                className="px-5 py-2 rounded-xl bg-primary text-white text-xs font-bold shadow-md hover:bg-primary-soft transition-all cursor-pointer"
              >
                Concluir
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default SugestaoAtrasoModal;
