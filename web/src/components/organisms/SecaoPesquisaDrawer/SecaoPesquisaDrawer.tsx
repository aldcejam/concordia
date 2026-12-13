import React, { useEffect, useId, useRef, useState } from 'react';
import { BadgeCheck, CircleAlert, FlaskConical, LockKeyhole, PenLine, Server, TriangleAlert, X } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { StatusBadge, type StatusBadgeVariant } from '@/components/atoms/StatusBadge';
import { TactileButton } from '@/components/atoms/TactileButton';
import { TextInput } from '@/components/atoms/TextInput/TextInput';
import { FormField } from '@/components/molecules/FormField/FormField';
import { problemMessage } from '@/services/apiProblem';
import type { ApontamentoPesquisaValores, EstadoSecao, SecaoPesquisa, ValidacaoOrientadorValores } from '@/types/thesisflow';
import { cn } from '@/utils/cn';
import { ROTULO_NATUREZA, ROTULO_TIPO, formatPercentual, formatQuantidade, previsaoPercentualSecao, rotuloUnidade } from '@/utils/thesisflow';

export interface SecaoPesquisaDrawerProps {
  isOpen: boolean;
  secao: SecaoPesquisa | null;
  estado?: EstadoSecao;
  onClose: () => void;
  onApontar?: (valores: ApontamentoPesquisaValores) => Promise<unknown> | void;
  onValidar?: (valores: ValidacaoOrientadorValores) => Promise<unknown> | void;
  onReportarAtraso?: (secao: SecaoPesquisa) => void;
  className?: string;
}

const BADGE_POR_ESTADO: Record<EstadoSecao, StatusBadgeVariant> = {
  completed: 'completed',
  in_progress: 'in_progress',
  accelerate: 'accelerate',
  locked: 'locked',
  planned: 'primary',
};

const ROTULO_BADGE: Partial<Record<EstadoSecao, string>> = {
  planned: 'PLANEJADA',
  in_progress: 'EM ESCRITA',
};

const lerNumero = (texto: string) => Number(texto.replace(',', '.'));
const numeroValido = (texto: string) => texto.trim() !== '' && Number.isFinite(lerNumero(texto)) && lerNumero(texto) >= 0;

function Fato({ rotulo, children }: { rotulo: string; children: React.ReactNode }) {
  return (
    <div className="rounded-lg border border-border bg-muted/30 p-3">
      <dt className="font-mono text-[10px] font-bold uppercase text-muted-foreground">{rotulo}</dt>
      <dd className="mt-1 font-mono text-sm font-extrabold text-foreground">{children}</dd>
    </div>
  );
}

function Barra({ rotulo, valor, meta, unidade, tom }: { rotulo: string; valor: number; meta: number; unidade: string; tom: 'primary' | 'muted' }) {
  const percentual = meta > 0 ? Math.min(100, (valor / meta) * 100) : 0;
  return (
    <div>
      <div className="mb-1 flex justify-between font-mono text-[10px] font-bold uppercase tracking-wider text-muted-foreground">
        <span>{rotulo}</span>
        <span className={tom === 'primary' ? 'text-primary' : 'text-foreground'}>
          {valor} / {formatQuantidade(meta, unidade)}
        </span>
      </div>
      <div
        className="h-2 overflow-hidden rounded-full bg-muted shadow-inner"
        role="progressbar"
        aria-valuenow={Math.round(percentual * 10) / 10}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label={`${rotulo}: ${valor} de ${formatQuantidade(meta, unidade)}`}
      >
        <div
          className={cn('h-full rounded-full transition-all duration-slow', tom === 'primary' ? 'bg-primary' : 'bg-primary/35')}
          style={{ width: `${percentual}%` }}
        />
      </div>
    </div>
  );
}

export const SecaoPesquisaDrawer: React.FC<SecaoPesquisaDrawerProps> = ({
  isOpen,
  secao,
  estado = 'planned',
  onClose,
  onApontar,
  onValidar,
  onReportarAtraso,
  className,
}) => {
  const tituloId = useId();
  const closeRef = useRef<HTMLButtonElement>(null);
  const anteriorRef = useRef<HTMLElement | null>(null);
  const [quantidade, setQuantidade] = useState('');
  const [observacao, setObservacao] = useState('');
  const [comAtraso, setComAtraso] = useState(false);
  const [motivoAtraso, setMotivoAtraso] = useState('');
  const [diasAtraso, setDiasAtraso] = useState('');
  const [erroQuantidade, setErroQuantidade] = useState<string | null>(null);
  const [erroApontamento, setErroApontamento] = useState<string | null>(null);
  const [sucessoApontamento, setSucessoApontamento] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);
  const [validadas, setValidadas] = useState('');
  const [parecer, setParecer] = useState('');
  const [erroValidadas, setErroValidadas] = useState<string | null>(null);
  const [erroValidacao, setErroValidacao] = useState<string | null>(null);
  const [sucessoValidacao, setSucessoValidacao] = useState<string | null>(null);
  const [validando, setValidando] = useState(false);

  const secaoId = secao?.id;
  const executada = secao?.quantidadeExecutada;
  const jaValidadas = secao?.paginasValidadas;
  useEffect(() => {
    setQuantidade(executada === undefined ? '' : String(executada));
  }, [secaoId, executada]);
  useEffect(() => {
    setValidadas(jaValidadas === undefined ? '' : String(jaValidadas));
  }, [secaoId, jaValidadas]);
  useEffect(() => {
    setObservacao('');
    setComAtraso(false);
    setMotivoAtraso('');
    setDiasAtraso('');
    setErroQuantidade(null);
    setErroApontamento(null);
    setSucessoApontamento(null);
    setParecer('');
    setErroValidadas(null);
    setErroValidacao(null);
    setSucessoValidacao(null);
  }, [secaoId]);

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

  if (!isOpen || !secao) return null;

  const emPaginas = secao.medidaEmPaginas;
  const unidade = emPaginas ? 'PAGINAS' : secao.unidadeMedida;
  const percentual = Math.min(100, Math.max(0, secao.percentualAtual));
  const quantidadeOk = numeroValido(quantidade);
  const quantidadeNumero = lerNumero(quantidade);
  const previsaoApontamento = quantidadeOk && !emPaginas ? previsaoPercentualSecao(secao, quantidadeNumero) : null;
  const validadasOk = numeroValido(validadas);
  const validadasNumero = lerNumero(validadas);
  const previsaoValidacao = validadasOk ? previsaoPercentualSecao(secao, secao.quantidadeExecutada, validadasNumero) : null;

  const apontar = async (event: React.FormEvent) => {
    event.preventDefault();
    setErroApontamento(null);
    setSucessoApontamento(null);
    if (!quantidadeOk) {
      setErroQuantidade(emPaginas ? 'Informe o total de páginas escritas (número maior ou igual a zero).' : 'Informe o total concluído (número maior ou igual a zero).');
      return;
    }
    if (emPaginas && quantidadeNumero < secao.paginasValidadas) {
      setErroQuantidade(`O orientador já validou ${secao.paginasValidadas} páginas; o total escrito não pode ficar abaixo disso.`);
      return;
    }
    const dias = diasAtraso.trim() === '' ? undefined : Number(diasAtraso);
    if (comAtraso && dias !== undefined && (!Number.isInteger(dias) || dias < 0)) {
      setErroQuantidade(null);
      setErroApontamento('Os dias de atraso devem ser um número inteiro maior ou igual a zero.');
      return;
    }
    setErroQuantidade(null);
    setSalvando(true);
    try {
      await onApontar?.({
        quantidadeExecutada: quantidadeNumero,
        observacao: observacao.trim() || undefined,
        motivoAtraso: comAtraso ? motivoAtraso.trim() || undefined : undefined,
        diasAtraso: comAtraso ? dias : undefined,
      });
      setSucessoApontamento(`Apontamento salvo: ${formatQuantidade(quantidadeNumero, unidade)} no total.`);
      setObservacao('');
      setComAtraso(false);
      setMotivoAtraso('');
      setDiasAtraso('');
    } catch (error) {
      setErroApontamento(problemMessage(error, 'Não foi possível registrar o apontamento.'));
    } finally {
      setSalvando(false);
    }
  };

  const validar = async (event: React.FormEvent) => {
    event.preventDefault();
    setErroValidacao(null);
    setSucessoValidacao(null);
    if (!validadasOk) {
      setErroValidadas('Informe o total de páginas validadas (número maior ou igual a zero).');
      return;
    }
    if (validadasNumero > secao.quantidadeExecutada) {
      setErroValidadas(`Só ${formatQuantidade(secao.quantidadeExecutada, 'PAGINAS')} foram escritas; o orientador não pode validar mais do que isso.`);
      return;
    }
    setErroValidadas(null);
    setValidando(true);
    try {
      await onValidar?.({ paginasValidadas: validadasNumero, observacao: parecer.trim() || undefined });
      setSucessoValidacao(`Validação registrada: ${validadasNumero} de ${formatQuantidade(secao.quantidadeExecutada, 'PAGINAS')}.`);
      setParecer('');
    } catch (error) {
      setErroValidacao(problemMessage(error, 'Não foi possível registrar a validação.'));
    } finally {
      setValidando(false);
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
              <p className="mb-2 flex flex-wrap items-center gap-2 font-mono text-xs font-bold uppercase opacity-90">
                <span>{secao.codigo}</span>
                <span className="opacity-40">•</span>
                <span>{ROTULO_TIPO[secao.tipo]}</span>
                <span className="opacity-40">•</span>
                <span>{ROTULO_NATUREZA[secao.natureza]}</span>
              </p>
              <h2 id={tituloId} className="pr-6 text-xl font-extrabold leading-snug">
                {secao.titulo}
              </h2>
            </div>
            <button
              ref={closeRef}
              type="button"
              onClick={onClose}
              aria-label="Fechar painel da seção"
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

          <div className="space-y-3 rounded-xl border border-border bg-muted/20 p-4" aria-label="Avanço da seção">
            {emPaginas ? (
              <>
                <Barra rotulo="Páginas escritas" valor={secao.quantidadeExecutada} meta={secao.metaQuantidade} unidade="PAGINAS" tom="muted" />
                <Barra rotulo="Páginas validadas" valor={secao.paginasValidadas} meta={secao.metaQuantidade} unidade="PAGINAS" tom="primary" />
                <p className="text-xs text-muted-foreground">O avanço conta só as páginas validadas pelo orientador.</p>
              </>
            ) : (
              <Barra rotulo="Concluído" valor={secao.quantidadeExecutada} meta={secao.metaQuantidade} unidade={secao.unidadeMedida} tom="primary" />
            )}
          </div>

          {secao.bloqueada && (
            <InlineAlert variant="warning" title="Seção bloqueada por dependências">
              <p className="flex flex-wrap items-center gap-2">
                <LockKeyhole className="size-4 shrink-0" aria-hidden />
                Aguardando
                {secao.bloqueadaPor.map((codigo) => (
                  <span key={codigo} className="rounded bg-card px-2 py-0.5 font-mono text-xs font-bold text-foreground">
                    {codigo}
                  </span>
                ))}
              </p>
            </InlineAlert>
          )}

          {(secao.requerComiteEtica || secao.requerCluster) && (
            <InlineAlert variant="info" title="Depende de terceiros">
              <ul className="space-y-1">
                {secao.requerComiteEtica && (
                  <li className="flex items-center gap-2">
                    <FlaskConical className="size-4 shrink-0" aria-hidden /> Aprovação do comitê de ética (CEP)
                  </li>
                )}
                {secao.requerCluster && (
                  <li className="flex items-center gap-2">
                    <Server className="size-4 shrink-0" aria-hidden /> Janela no cluster de benchmarks
                  </li>
                )}
              </ul>
            </InlineAlert>
          )}

          <dl className="grid grid-cols-2 gap-3">
            <Fato rotulo="Meta">{formatQuantidade(secao.metaQuantidade, unidade)}</Fato>
            <Fato rotulo="Peso estimado">{formatQuantidade(secao.pesoEstimado, 'PAGINAS')}-equiv.</Fato>
            <Fato rotulo="Peso no trabalho">{secao.peso === null || secao.peso === undefined ? '—' : formatPercentual(secao.peso)}</Fato>
            <Fato rotulo="Medida">{emPaginas ? 'Páginas validadas' : 'Unidades concluídas'}</Fato>
          </dl>

          <form onSubmit={apontar} noValidate className="space-y-4 rounded-xl border border-border bg-card p-5 shadow-sm" aria-label="Apontar avanço">
            <h3 className="text-xs font-extrabold uppercase tracking-widest text-muted-foreground">
              {emPaginas ? 'Apontar páginas escritas' : 'Apontar avanço'}
            </h3>
            <FormField
              label={emPaginas ? 'Total de páginas escritas' : `Total concluído (${rotuloUnidade(secao.unidadeMedida)})`}
              hint="Informe o total acumulado na seção, não apenas o de hoje."
              error={erroQuantidade}
              required
            >
              {(field) => (
                <TextInput {...field} type="text" inputMode="decimal" className="font-mono" value={quantidade} onChange={(event) => setQuantidade(event.target.value)} />
              )}
            </FormField>
            {emPaginas ? (
              <p className="font-mono text-xs text-muted-foreground">Páginas escritas não movem o percentual até o orientador validá-las.</p>
            ) : (
              previsaoApontamento !== null && (
                <p className="font-mono text-xs text-muted-foreground" aria-live="polite">
                  Percentual previsto: <strong className="text-primary">{formatPercentual(previsaoApontamento)}</strong>
                </p>
              )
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

            {erroApontamento && (
              <InlineAlert variant="error" onDismiss={() => setErroApontamento(null)}>
                {erroApontamento}
              </InlineAlert>
            )}
            {sucessoApontamento && <InlineAlert variant="success">{sucessoApontamento}</InlineAlert>}

            <TactileButton type="submit" variant="primary" size="lg" className="h-12 w-full" loading={salvando} leftIcon={<PenLine className="size-4" />}>
              Salvar apontamento
            </TactileButton>
          </form>

          {emPaginas && (
            <form onSubmit={validar} noValidate className="space-y-4 rounded-xl border border-primary/30 bg-primary/5 p-5" aria-label="Validação do orientador">
              <h3 className="text-xs font-extrabold uppercase tracking-widest text-primary">Validação do orientador</h3>
              <FormField
                label="Total de páginas validadas"
                hint={`Até ${formatQuantidade(secao.quantidadeExecutada, 'PAGINAS')} escritas.`}
                error={erroValidadas}
                required
              >
                {(field) => (
                  <TextInput {...field} type="text" inputMode="decimal" className="font-mono" value={validadas} onChange={(event) => setValidadas(event.target.value)} />
                )}
              </FormField>
              {previsaoValidacao !== null && (
                <p className="font-mono text-xs text-muted-foreground" aria-live="polite">
                  Percentual previsto: <strong className="text-primary">{formatPercentual(previsaoValidacao)}</strong>
                </p>
              )}
              <FormField label="Parecer do orientador">
                {(field) => <TextInput {...field} value={parecer} onChange={(event) => setParecer(event.target.value)} placeholder="Ex.: revisar a seção 2.3" />}
              </FormField>

              {erroValidacao && (
                <InlineAlert variant="error" onDismiss={() => setErroValidacao(null)}>
                  {erroValidacao}
                </InlineAlert>
              )}
              {sucessoValidacao && <InlineAlert variant="success">{sucessoValidacao}</InlineAlert>}

              <TactileButton
                type="submit"
                variant="outline"
                size="lg"
                className="h-12 w-full"
                loading={validando}
                disabled={!onValidar}
                leftIcon={<BadgeCheck className="size-4" />}
              >
                Registrar validação
              </TactileButton>
            </form>
          )}

          {estado !== 'completed' && (
            <section className="rounded-xl border border-warning/30 bg-warning-soft/60 p-5">
              <h3 className="flex items-center gap-2 text-sm font-extrabold text-warning">
                <TriangleAlert className="size-4" aria-hidden /> Esta seção está atrasada?
              </h3>
              <p className="mt-1 text-xs leading-relaxed text-foreground/80">
                Reporte o atraso para o ThesisFlow sugerir frentes teóricas independentes para adiantar enquanto isso.
              </p>
              <TactileButton
                variant="action"
                size="lg"
                className="mt-3 h-12 w-full"
                onClick={() => onReportarAtraso?.(secao)}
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

SecaoPesquisaDrawer.displayName = 'SecaoPesquisaDrawer';
