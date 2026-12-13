import React, { useEffect, useId, useRef, useState } from 'react';
import { CircleAlert, Clock, GitBranch, LockKeyhole, Save, TriangleAlert, Users, X } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { StatusBadge, type StatusBadgeVariant } from '@/components/atoms/StatusBadge';
import { TactileButton } from '@/components/atoms/TactileButton';
import { TextInput } from '@/components/atoms/TextInput/TextInput';
import { FormField } from '@/components/molecules/FormField/FormField';
import { problemMessage } from '@/services/apiProblem';
import type { ApontamentoValores, BacklogItem, EstadoNoBacklog } from '@/types/devflow';
import { cn } from '@/utils/cn';
import { formatHoras, formatPercentual, previsaoPercentual } from '@/utils/devflow';

export interface BacklogItemDrawerProps {
  isOpen: boolean;
  item: BacklogItem | null;
  estado?: EstadoNoBacklog;
  onClose: () => void;
  onApontar?: (valores: ApontamentoValores) => Promise<unknown> | void;
  onAlternarCriterios?: (atendidos: boolean) => Promise<unknown> | void;
  onReportarAtraso?: (item: BacklogItem) => void;
  className?: string;
}

const BADGE_POR_ESTADO: Record<EstadoNoBacklog, StatusBadgeVariant> = {
  completed: 'completed',
  in_progress: 'in_progress',
  accelerate: 'accelerate',
  locked: 'locked',
  planned: 'primary',
};

const ROTULO_BADGE: Partial<Record<EstadoNoBacklog, string>> = {
  planned: 'PLANEJADO',
};

function Fato({ rotulo, children }: { rotulo: string; children: React.ReactNode }) {
  return (
    <div className="rounded-lg border border-border bg-muted/30 p-3">
      <dt className="font-mono text-[10px] font-bold uppercase text-muted-foreground">{rotulo}</dt>
      <dd className="mt-1 font-mono text-sm font-extrabold text-foreground">{children}</dd>
    </div>
  );
}

export const BacklogItemDrawer: React.FC<BacklogItemDrawerProps> = ({
  isOpen,
  item,
  estado = 'planned',
  onClose,
  onApontar,
  onAlternarCriterios,
  onReportarAtraso,
  className,
}) => {
  const tituloId = useId();
  const closeRef = useRef<HTMLButtonElement>(null);
  const anteriorRef = useRef<HTMLElement | null>(null);
  const [horas, setHoras] = useState('');
  const [observacao, setObservacao] = useState('');
  const [comAtraso, setComAtraso] = useState(false);
  const [motivoAtraso, setMotivoAtraso] = useState('');
  const [diasAtraso, setDiasAtraso] = useState('');
  const [erroCampo, setErroCampo] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);
  const [alternando, setAlternando] = useState(false);

  const itemId = item?.id;
  const horasConsumidas = item?.horasConsumidas;
  useEffect(() => {
    setHoras(horasConsumidas === undefined ? '' : String(horasConsumidas));
  }, [itemId, horasConsumidas]);
  useEffect(() => {
    setObservacao('');
    setComAtraso(false);
    setMotivoAtraso('');
    setDiasAtraso('');
    setErroCampo(null);
    setErro(null);
    setSucesso(null);
  }, [itemId]);

  useEffect(() => {
    if (!isOpen) return;
    anteriorRef.current = document.activeElement as HTMLElement | null;
    const timer = setTimeout(() => closeRef.current?.focus(), 50);
    const overflowOriginal = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      clearTimeout(timer);
      document.body.style.overflow = overflowOriginal;
      anteriorRef.current?.focus?.();
    };
  }, [isOpen]);

  useEffect(() => {
    if (!isOpen) return;
    const aoTeclar = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        onClose();
      }
    };
    window.addEventListener('keydown', aoTeclar);
    return () => window.removeEventListener('keydown', aoTeclar);
  }, [isOpen, onClose]);

  if (!isOpen || !item) return null;

  const horasNumero = Number(horas.replace(',', '.'));
  const horasValidas = horas.trim() !== '' && Number.isFinite(horasNumero) && horasNumero >= 0;
  const previsao = horasValidas ? previsaoPercentual(horasNumero, item.horasEstimadas, item.criteriosAtendidos) : null;
  const travadoSemAceite = horasValidas && !item.criteriosAtendidos && (horasNumero / item.horasEstimadas) * 100 >= 99;
  const percentual = Math.min(100, Math.max(0, item.percentualAtual));

  const apontar = async (event: React.FormEvent) => {
    event.preventDefault();
    setErro(null);
    setSucesso(null);
    if (!horasValidas) {
      setErroCampo('Informe o total de horas consumidas (número maior ou igual a zero).');
      return;
    }
    const dias = diasAtraso.trim() === '' ? undefined : Number(diasAtraso);
    if (comAtraso && dias !== undefined && (!Number.isInteger(dias) || dias < 0)) {
      setErroCampo(null);
      setErro('Os dias de atraso devem ser um número inteiro maior ou igual a zero.');
      return;
    }
    setErroCampo(null);
    setSalvando(true);
    try {
      await onApontar?.({
        horasConsumidas: horasNumero,
        observacao: observacao.trim() || undefined,
        motivoAtraso: comAtraso ? motivoAtraso.trim() || undefined : undefined,
        diasAtraso: comAtraso ? dias : undefined,
      });
      setSucesso(`Apontamento salvo: ${formatHoras(horasNumero)} consumidas no total.`);
      setObservacao('');
      setComAtraso(false);
      setMotivoAtraso('');
      setDiasAtraso('');
    } catch (error) {
      setErro(problemMessage(error, 'Não foi possível registrar o apontamento.'));
    } finally {
      setSalvando(false);
    }
  };

  const alternarCriterios = async () => {
    setErro(null);
    setSucesso(null);
    setAlternando(true);
    try {
      await onAlternarCriterios?.(!item.criteriosAtendidos);
    } catch (error) {
      setErro(problemMessage(error, 'Não foi possível atualizar os critérios de aceite.'));
    } finally {
      setAlternando(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end bg-background/80 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby={tituloId}
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <div className={cn('relative flex h-full w-full max-w-lg flex-col overflow-y-auto border-l border-border bg-card shadow-2xl', className)}>
        <div className="sticky top-0 z-10 border-b border-border bg-primary px-6 py-6 text-primary-foreground shadow-md">
          <div className="flex items-start justify-between gap-4">
            <div className="min-w-0 flex-1">
              <p className="mb-2 flex flex-wrap items-center gap-2 font-mono text-xs font-bold opacity-90">
                <span>{item.chave}</span>
                {item.tipo && (
                  <>
                    <span className="opacity-40">•</span>
                    <span>{item.tipo === 'HISTORIA' ? 'HISTÓRIA' : 'TAREFA'}</span>
                  </>
                )}
              </p>
              <h2 id={tituloId} className="pr-6 text-xl font-extrabold leading-snug">
                {item.titulo}
              </h2>
            </div>
            <button
              ref={closeRef}
              type="button"
              onClick={onClose}
              aria-label="Fechar painel do item"
              className="grid size-12 shrink-0 place-items-center rounded-full text-primary-foreground/80 transition-colors duration-fast hover:bg-primary-deep/50 hover:text-primary-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
            >
              <X className="size-5" />
            </button>
          </div>
        </div>

        <div className="flex-1 space-y-6 p-6">
          <div className="flex items-center justify-between gap-3">
            <StatusBadge variant={BADGE_POR_ESTADO[estado]} label={ROTULO_BADGE[estado]} showIcon={false} />
            <span className="font-mono text-sm font-extrabold text-primary" aria-label={`Percentual atual ${formatPercentual(percentual)}`}>
              {formatPercentual(percentual)}
            </span>
          </div>
          <div
            className="h-2 overflow-hidden rounded-full bg-muted shadow-inner"
            role="progressbar"
            aria-valuenow={percentual}
            aria-valuemin={0}
            aria-valuemax={100}
            aria-label="Progresso do item"
          >
            <div className="h-full rounded-full bg-primary transition-all duration-slow" style={{ width: `${percentual}%` }} />
          </div>

          {item.bloqueada && (
            <InlineAlert variant="warning" title="Item bloqueado por dependências">
              <p className="flex flex-wrap items-center gap-2">
                <LockKeyhole className="size-4 shrink-0" aria-hidden />
                Aguardando
                {item.bloqueadaPor.map((chave) => (
                  <span key={chave} className="rounded bg-card px-2 py-0.5 font-mono text-xs font-bold text-foreground">
                    {chave}
                  </span>
                ))}
              </p>
            </InlineAlert>
          )}

          <dl className="grid grid-cols-2 gap-3">
            <Fato rotulo="Story points">{item.storyPoints}</Fato>
            <Fato rotulo="Valor de negócio">{item.valorNegocio ?? '—'}</Fato>
            <Fato rotulo="Horas consumidas">
              <span className="inline-flex items-center gap-1.5">
                <Clock className="size-3.5 text-muted-foreground" aria-hidden />
                {formatHoras(item.horasConsumidas)} / {formatHoras(item.horasEstimadas)}
              </span>
            </Fato>
            <Fato rotulo="Squad">
              <span className="inline-flex items-center gap-1.5">
                <Users className="size-3.5 text-muted-foreground" aria-hidden />
                {item.squad ?? '—'}
              </span>
            </Fato>
            <div className="col-span-2 rounded-lg border border-border bg-muted/30 p-3">
              <dt className="font-mono text-[10px] font-bold uppercase text-muted-foreground">Branch</dt>
              <dd className="mt-1 flex items-center gap-1.5 break-all font-mono text-sm font-extrabold text-foreground">
                <GitBranch className="size-3.5 shrink-0 text-muted-foreground" aria-hidden />
                {item.branch ?? 'sem branch'}
              </dd>
            </div>
          </dl>

          <section aria-labelledby={`${tituloId}-criterios`} className="rounded-xl border border-border bg-card p-5 shadow-sm">
            <h3 id={`${tituloId}-criterios`} className="text-xs font-extrabold uppercase tracking-widest text-muted-foreground">
              Critérios de aceite
            </h3>
            <button
              type="button"
              role="switch"
              aria-checked={item.criteriosAtendidos}
              disabled={alternando || !onAlternarCriterios}
              onClick={alternarCriterios}
              className="mt-3 flex min-h-12 w-full items-center justify-between gap-3 rounded-xl border border-border bg-background px-4 text-left text-sm font-bold text-foreground transition-colors duration-fast hover:border-primary/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-60"
            >
              <span>{item.criteriosAtendidos ? 'Critérios atendidos' : 'Critérios pendentes'}</span>
              <span
                aria-hidden
                className={cn(
                  'relative inline-flex h-7 w-12 shrink-0 items-center rounded-full border transition-colors duration-fast',
                  item.criteriosAtendidos ? 'border-primary-deep bg-primary' : 'border-border bg-muted',
                )}
              >
                <span
                  className={cn(
                    'size-5 rounded-full bg-white shadow transition-transform duration-fast',
                    item.criteriosAtendidos ? 'translate-x-6' : 'translate-x-1',
                  )}
                />
              </span>
            </button>
            <p className="mt-2 text-xs text-muted-foreground">
              Sem os critérios atendidos o percentual não passa de 99%; o item só chega a 100% com o aceite.
            </p>
          </section>

          <form onSubmit={apontar} noValidate className="space-y-4 rounded-xl border border-border bg-card p-5 shadow-sm" aria-label="Apontar horas">
            <h3 className="text-xs font-extrabold uppercase tracking-widest text-muted-foreground">Apontar horas</h3>
            <FormField
              label="Total de horas consumidas"
              hint="Informe o total acumulado no item, não apenas as horas de hoje."
              error={erroCampo}
              required
            >
              {(field) => (
                <TextInput
                  {...field}
                  type="text"
                  inputMode="decimal"
                  className="font-mono"
                  value={horas}
                  onChange={(event) => setHoras(event.target.value)}
                />
              )}
            </FormField>
            {previsao !== null && (
              <p className="font-mono text-xs text-muted-foreground" aria-live="polite">
                Percentual previsto: <strong className="text-primary">{formatPercentual(previsao)}</strong>
                {travadoSemAceite && <span className="text-action-deep"> — travado em 99% até os critérios serem atendidos</span>}
              </p>
            )}
            <FormField label="Observação">
              {(field) => <TextInput {...field} value={observacao} onChange={(event) => setObservacao(event.target.value)} placeholder="O que foi feito neste período" />}
            </FormField>

            <div>
              <label className="flex min-h-12 cursor-pointer items-center gap-3 text-sm font-bold text-foreground">
                <input
                  type="checkbox"
                  checked={comAtraso}
                  onChange={(event) => setComAtraso(event.target.checked)}
                  className="size-5 rounded border-input accent-[var(--primary)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                />
                Registrar atraso neste apontamento
              </label>
              {comAtraso && (
                <div className="mt-2 grid gap-4 sm:grid-cols-[1fr_8rem]">
                  <FormField label="Motivo do atraso">
                    {(field) => <TextInput {...field} value={motivoAtraso} onChange={(event) => setMotivoAtraso(event.target.value)} />}
                  </FormField>
                  <FormField label="Dias de atraso">
                    {(field) => (
                      <TextInput {...field} type="number" min={0} inputMode="numeric" className="font-mono" value={diasAtraso} onChange={(event) => setDiasAtraso(event.target.value)} />
                    )}
                  </FormField>
                </div>
              )}
            </div>

            {erro && (
              <InlineAlert variant="error" onDismiss={() => setErro(null)}>
                {erro}
              </InlineAlert>
            )}
            {sucesso && <InlineAlert variant="success">{sucesso}</InlineAlert>}

            <TactileButton type="submit" variant="primary" size="lg" className="h-12 w-full" loading={salvando} leftIcon={<Save className="size-4" />}>
              Salvar apontamento
            </TactileButton>
          </form>

          {estado !== 'completed' && (
            <section className="rounded-xl border border-warning/30 bg-warning-soft/60 p-5">
              <h3 className="flex items-center gap-2 text-sm font-extrabold text-warning">
                <TriangleAlert className="size-4" aria-hidden /> Este item está atrasado?
              </h3>
              <p className="mt-1 text-xs leading-relaxed text-foreground/80">
                Reporte o atraso para o Concordia sugerir quais itens independentes podem ser adiantados no sprint.
              </p>
              <TactileButton
                variant="action"
                size="lg"
                className="mt-3 h-12 w-full"
                onClick={() => onReportarAtraso?.(item)}
                disabled={!onReportarAtraso}
                leftIcon={<CircleAlert className="size-4" />}
              >
                Reportar atraso
              </TactileButton>
            </section>
          )}
        </div>
      </div>
    </div>
  );
};

BacklogItemDrawer.displayName = 'BacklogItemDrawer';
