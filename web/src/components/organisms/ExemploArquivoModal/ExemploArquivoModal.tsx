import React, { useEffect, useId, useRef, useState } from 'react';
import { Check, Copy, Download, FileSearch, Sparkles, X } from 'lucide-react';
import { TactileButton } from '@/components/atoms/TactileButton';
import type { ConteudoExemplo, ExemploArquivo } from '@/exemplos/exemplosImportacao';
import { cn } from '@/utils/cn';

export interface ExemploArquivoModalProps {
  exemplos: ExemploArquivo[];
  inicial?: string;
  onFechar: () => void;
  onUsar?: (exemplo: ExemploArquivo) => void | Promise<void>;
}

const numero = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 2 });
const moeda = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

function baixar(exemplo: ExemploArquivo) {
  const link = document.createElement('a');
  let url = exemplo.arquivo.url;
  let temporaria: string | null = null;
  if (!url && exemplo.conteudo.tipo === 'texto') {
    temporaria = URL.createObjectURL(new Blob([exemplo.conteudo.texto], { type: exemplo.arquivo.tipoMime }));
    url = temporaria;
  }
  if (!url) return;
  link.href = url;
  link.download = exemplo.arquivo.nome;
  document.body.appendChild(link);
  link.click();
  link.remove();
  if (temporaria) URL.revokeObjectURL(temporaria);
}

const ConteudoTexto: React.FC<{ texto: string; nome: string }> = ({ texto, nome }) => {
  const linhas = texto.replace(/\n$/, '').split('\n');
  return (
    <figure className="overflow-hidden rounded-xl border border-border bg-muted/40">
      <figcaption className="border-b border-border bg-muted px-4 py-2 font-mono text-[11px] font-bold text-muted-foreground">{nome}</figcaption>
      <pre className="max-h-[45dvh] overflow-auto py-3 text-xs leading-relaxed" tabIndex={0} aria-label={`Conteúdo de ${nome}`}>
        <code className="grid grid-cols-[auto_1fr]">
          {linhas.map((linha, indice) => (
            <React.Fragment key={indice}>
              <span className="select-none px-3 text-right font-mono text-muted-foreground/60" aria-hidden>
                {indice + 1}
              </span>
              <span className="whitespace-pre pr-4 font-mono text-foreground">{linha || ' '}</span>
            </React.Fragment>
          ))}
        </code>
      </pre>
    </figure>
  );
};

const ConteudoTabela: React.FC<{ conteudo: Extract<ConteudoExemplo, { tipo: 'tabela' }>; nome: string }> = ({ conteudo, nome }) => {
  const emReais = new Set((conteudo.colunasMoeda ?? []).map((coluna) => conteudo.colunas.indexOf(coluna)));
  const formatar = (valor: string | number | null, coluna: number) =>
    typeof valor === 'number' ? (emReais.has(coluna) ? moeda : numero).format(valor) : (valor ?? '');
  return (
    <figure className="overflow-hidden rounded-xl border border-border bg-card">
      <figcaption className="border-b border-border bg-muted px-4 py-2 font-mono text-[11px] font-bold text-muted-foreground">{nome}</figcaption>
      <dl className="flex flex-wrap gap-x-6 gap-y-1 border-b border-border px-4 py-2 text-xs">
        {conteudo.acima.map(([rotulo, valor]) => (
          <div key={rotulo} className="flex gap-2">
            <dt className="font-bold text-muted-foreground">{rotulo}</dt>
            <dd className="text-foreground">{valor}</dd>
          </div>
        ))}
      </dl>
      <div className="max-h-[45dvh] overflow-auto" tabIndex={0} aria-label={`Planilha ${nome}`}>
        <table className="w-full min-w-[640px] border-collapse text-xs">
          <thead className="sticky top-0 bg-primary-deep text-white">
            <tr>
              {conteudo.colunas.map((coluna) => (
                <th key={coluna} scope="col" className="whitespace-nowrap px-3 py-2 text-left font-bold">
                  {coluna}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {conteudo.linhas.map((linha, indice) => {
              const grupo = linha.every((valor) => typeof valor !== 'number');
              return (
                <tr key={indice} className={cn('border-t border-border', grupo ? 'bg-primary/10 font-extrabold' : 'odd:bg-muted/30')}>
                  {linha.map((valor, coluna) => (
                    <td
                      key={coluna}
                      className={cn('whitespace-nowrap px-3 py-1.5', typeof valor === 'number' && 'text-right font-mono')}
                    >
                      {formatar(valor, coluna)}
                    </td>
                  ))}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </figure>
  );
};

export const ExemploArquivoModal: React.FC<ExemploArquivoModalProps> = ({ exemplos, inicial, onFechar, onUsar }) => {
  const tituloId = useId();
  const fecharRef = useRef<HTMLButtonElement>(null);
  const [ativoId, setAtivoId] = useState(inicial ?? exemplos[0]?.id);
  const [copiado, setCopiado] = useState(false);
  const [usando, setUsando] = useState(false);
  const ativo = exemplos.find((exemplo) => exemplo.id === ativoId) ?? exemplos[0];

  useEffect(() => {
    fecharRef.current?.focus();
    const overflowAnterior = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const aoTeclar = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onFechar();
    };
    document.addEventListener('keydown', aoTeclar);
    return () => {
      document.body.style.overflow = overflowAnterior;
      document.removeEventListener('keydown', aoTeclar);
    };
  }, [onFechar]);

  if (!ativo) return null;

  const copiar = async () => {
    if (ativo.conteudo.tipo !== 'texto') return;
    await navigator.clipboard?.writeText(ativo.conteudo.texto);
    setCopiado(true);
    window.setTimeout(() => setCopiado(false), 2000);
  };

  const usar = async () => {
    if (!onUsar) return;
    setUsando(true);
    try {
      await onUsar(ativo);
      onFechar();
    } finally {
      setUsando(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 p-0 backdrop-blur-sm sm:items-center sm:p-4"
      onMouseDown={(event) => event.target === event.currentTarget && onFechar()}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby={tituloId}
        className="flex max-h-[100dvh] w-full max-w-4xl flex-col overflow-hidden rounded-t-2xl border border-border bg-card text-foreground shadow-2xl sm:max-h-[calc(100dvh-2rem)] sm:rounded-2xl"
      >
        <header className="flex shrink-0 items-start justify-between gap-4 border-b border-border px-5 py-4 sm:px-6">
          <div className="flex items-center gap-3">
            <span className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
              <FileSearch className="size-5" aria-hidden />
            </span>
            <div>
              <p className="text-[10px] font-extrabold uppercase tracking-widest text-muted-foreground">Arquivo de exemplo</p>
              <h2 id={tituloId} className="text-lg font-extrabold leading-tight">
                {ativo.rotulo}
              </h2>
            </div>
          </div>
          <button
            ref={fecharRef}
            type="button"
            onClick={onFechar}
            aria-label="Fechar exemplo"
            className="flex size-9 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            <X className="size-5" aria-hidden />
          </button>
        </header>

        {exemplos.length > 1 && (
          <div role="tablist" aria-label="Formatos de arquivo" className="flex shrink-0 gap-2 overflow-x-auto border-b border-border px-5 py-3 sm:px-6">
            {exemplos.map((exemplo) => (
              <button
                key={exemplo.id}
                type="button"
                role="tab"
                aria-selected={exemplo.id === ativo.id}
                onClick={() => setAtivoId(exemplo.id)}
                className={cn(
                  'min-h-10 shrink-0 rounded-full border px-4 text-xs font-extrabold transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                  exemplo.id === ativo.id ? 'border-primary bg-primary/10 text-primary' : 'border-border text-muted-foreground hover:bg-muted',
                )}
              >
                {exemplo.rotulo}
              </button>
            ))}
          </div>
        )}

        <div role={exemplos.length > 1 ? 'tabpanel' : undefined} className="min-h-0 flex-1 space-y-5 overflow-y-auto px-5 py-5 sm:px-6">
          <p className="text-sm text-muted-foreground">{ativo.descricao}</p>

          {ativo.conteudo.tipo === 'texto' ? (
            <ConteudoTexto texto={ativo.conteudo.texto} nome={ativo.arquivo.nome} />
          ) : (
            <ConteudoTabela conteudo={ativo.conteudo} nome={ativo.arquivo.nome} />
          )}

          <section aria-labelledby={`${tituloId}-campos`} className="space-y-2">
            <h3 id={`${tituloId}-campos`} className="text-xs font-extrabold uppercase tracking-widest text-muted-foreground">
              Campos
            </h3>
            <dl className="divide-y divide-border rounded-xl border border-border">
              {ativo.campos.map((campo) => (
                <div key={campo.nome} className="grid gap-1 px-4 py-2.5 sm:grid-cols-[minmax(0,15rem)_1fr] sm:gap-4">
                  <dt className="flex flex-wrap items-center gap-2">
                    <code className="break-all font-mono text-xs font-bold text-foreground">{campo.nome}</code>
                    {campo.obrigatorio && (
                      <span className="rounded-full bg-action/15 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-action-deep">
                        obrigatório
                      </span>
                    )}
                  </dt>
                  <dd className="text-xs text-muted-foreground">{campo.descricao}</dd>
                </div>
              ))}
            </dl>
          </section>

          {ativo.regras && ativo.regras.length > 0 && (
            <section aria-labelledby={`${tituloId}-regras`} className="space-y-2">
              <h3 id={`${tituloId}-regras`} className="text-xs font-extrabold uppercase tracking-widest text-muted-foreground">
                Como o arquivo é lido
              </h3>
              <ul className="list-disc space-y-1 pl-5 text-xs text-muted-foreground">
                {ativo.regras.map((regra) => (
                  <li key={regra}>{regra}</li>
                ))}
              </ul>
            </section>
          )}
        </div>

        <footer className="grid shrink-0 grid-cols-2 gap-2 border-t border-border px-5 py-4 sm:flex sm:items-center sm:justify-end sm:px-6 [&>*:last-child:nth-child(odd)]:col-span-2">
          {ativo.conteudo.tipo === 'texto' && (
            <TactileButton
              variant="ghost"
              size="md"
              onClick={() => void copiar()}
              leftIcon={copiado ? <Check className="size-4" aria-hidden /> : <Copy className="size-4" aria-hidden />}
            >
              {copiado ? 'Copiado' : 'Copiar'}
            </TactileButton>
          )}
          <TactileButton variant="outline" size="md" onClick={() => baixar(ativo)} leftIcon={<Download className="size-4" aria-hidden />}>
            Baixar {ativo.arquivo.nome.slice(ativo.arquivo.nome.lastIndexOf('.'))}
          </TactileButton>
          {onUsar && (
            <TactileButton
              variant="action"
              size="md"
              loading={usando}
              onClick={() => void usar()}
              leftIcon={<Sparkles className="size-4" aria-hidden />}
            >
              Usar este exemplo
            </TactileButton>
          )}
        </footer>
      </div>
    </div>
  );
};

ExemploArquivoModal.displayName = 'ExemploArquivoModal';

export interface VerExemploArquivoProps extends Omit<ExemploArquivoModalProps, 'onFechar'> {
  className?: string;
}

export const VerExemploArquivo: React.FC<VerExemploArquivoProps> = ({ className, ...modal }) => {
  const [aberto, setAberto] = useState(false);
  const botaoRef = useRef<HTMLButtonElement>(null);
  const fechar = React.useCallback(() => {
    setAberto(false);
    botaoRef.current?.focus();
  }, []);

  return (
    <>
      <TactileButton
        ref={botaoRef}
        variant="outline"
        size="md"
        className={className}
        onClick={() => setAberto(true)}
        leftIcon={<FileSearch className="size-4" aria-hidden />}
      >
        Ver exemplo do arquivo
      </TactileButton>
      {aberto && <ExemploArquivoModal {...modal} onFechar={fechar} />}
    </>
  );
};

VerExemploArquivo.displayName = 'VerExemploArquivo';
