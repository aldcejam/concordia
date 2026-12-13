import React, { useId, useMemo, useState } from 'react';
import { FileCode2, FileText, ListChecks, Rocket } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { FileDropzone } from '@/components/molecules/FileDropzone/FileDropzone';
import { VerExemploArquivo } from '@/components/organisms/ExemploArquivoModal/ExemploArquivoModal';
import { EXEMPLO_ESTRUTURA_JSON, EXEMPLO_SUMARIO_MARKDOWN } from '@/exemplos/exemplosImportacao';
import type { EstruturaTccImportacao } from '@/types/thesisflow';
import { cn } from '@/utils/cn';
import { analisarEstruturaJson, analisarSumarioMarkdown } from '@/utils/thesisflow';

export type FormatoImportacaoTcc = 'markdown' | 'json';

export type ImportacaoTcc = { formato: 'markdown'; conteudo: string } | { formato: 'json'; estrutura: EstruturaTccImportacao };

export interface TccImportPanelProps {
  onImportar: (importacao: ImportacaoTcc) => void;
  isImporting?: boolean;
  errorMessage?: string | null;
  initialFormato?: FormatoImportacaoTcc;
  initialText?: string;
  className?: string;
}

const EXEMPLOS = [EXEMPLO_SUMARIO_MARKDOWN, EXEMPLO_ESTRUTURA_JSON];
const FORMATO_DO_EXEMPLO: Record<string, FormatoImportacaoTcc> = {
  [EXEMPLO_SUMARIO_MARKDOWN.id]: 'markdown',
  [EXEMPLO_ESTRUTURA_JSON.id]: 'json',
};

const FORMATOS: Record<FormatoImportacaoTcc, { rotulo: string; extensoes: string[]; placeholder: string; icone: React.ElementType }> = {
  markdown: {
    rotulo: 'Sumário (Markdown)',
    extensoes: ['.md', '.markdown', '.txt'],
    placeholder: '---\ntitulo: …\norientador: …\n---\n## [CAP-1] Fundamentação\n### [SEC-1.1] Revisão | tipo=TEXTUAL | natureza=SLR | meta=15',
    icone: FileText,
  },
  json: {
    rotulo: 'Estrutura (JSON)',
    extensoes: ['.json'],
    placeholder: '{ "titulo": "…", "orientador": "…", "blocos": [ … ] }',
    icone: FileCode2,
  },
};

export const TccImportPanel: React.FC<TccImportPanelProps> = ({
  onImportar,
  isImporting = false,
  errorMessage = null,
  initialFormato = 'markdown',
  initialText = '',
  className,
}) => {
  const areaId = useId();
  const [formato, setFormato] = useState<FormatoImportacaoTcc>(initialFormato);
  const [texto, setTexto] = useState(initialText);
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [lendo, setLendo] = useState(false);
  const [rejeitado, setRejeitado] = useState<string | null>(null);

  const analise = useMemo(() => {
    if (texto.trim() === '') return null;
    return formato === 'markdown' ? analisarSumarioMarkdown(texto) : analisarEstruturaJson(texto);
  }, [formato, texto]);
  const atual = FORMATOS[formato];

  const trocarFormato = (novo: FormatoImportacaoTcc) => {
    if (novo === formato) return;
    setFormato(novo);
    setTexto('');
    setArquivo(null);
    setRejeitado(null);
  };

  const lerArquivo = async (selecionado: File) => {
    setRejeitado(null);
    setArquivo(selecionado);
    setLendo(true);
    try {
      setTexto(await selecionado.text());
    } finally {
      setLendo(false);
    }
  };

  const importar = () => {
    if (!analise?.ok) return;
    onImportar(formato === 'markdown' ? { formato, conteudo: texto } : { formato, estrutura: analise.estrutura });
  };

  return (
    <div className={cn('space-y-5', className)}>
      <div role="radiogroup" aria-label="Formato da estrutura" className="grid grid-cols-2 gap-2">
        {(Object.keys(FORMATOS) as FormatoImportacaoTcc[]).map((chave) => {
          const { rotulo, icone: Icone } = FORMATOS[chave];
          return (
            <button
              key={chave}
              type="button"
              role="radio"
              aria-checked={formato === chave}
              onClick={() => trocarFormato(chave)}
              className={cn(
                'inline-flex min-h-12 items-center justify-center gap-2 rounded-xl border px-3 text-sm font-extrabold transition-colors duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                formato === chave ? 'border-primary bg-primary/10 text-primary' : 'border-border bg-card text-muted-foreground hover:bg-muted',
              )}
            >
              <Icone className="size-4" aria-hidden />
              {rotulo}
            </button>
          );
        })}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-dashed border-border bg-muted/30 px-4 py-3">
        <p className="text-xs text-muted-foreground">Não sabe como montar o arquivo? Veja um trabalho completo, campo a campo.</p>
        <VerExemploArquivo
          exemplos={EXEMPLOS}
          inicial={formato === 'markdown' ? EXEMPLO_SUMARIO_MARKDOWN.id : EXEMPLO_ESTRUTURA_JSON.id}
          onUsar={(exemplo) => {
            if (exemplo.conteudo.tipo !== 'texto') return;
            setFormato(FORMATO_DO_EXEMPLO[exemplo.id] ?? formato);
            setArquivo(null);
            setRejeitado(null);
            setTexto(exemplo.conteudo.texto);
          }}
        />
      </div>

      <FileDropzone
        accept={atual.extensoes}
        file={arquivo}
        loading={lendo}
        loadingLabel="Lendo arquivo…"
        title={formato === 'markdown' ? 'Arraste o sumário em Markdown aqui' : 'Arraste o JSON da estrutura aqui'}
        onFileSelected={(selecionado) => void lerArquivo(selecionado)}
        onRejected={(recusado) => setRejeitado(recusado.name)}
        onClear={() => {
          setArquivo(null);
          setTexto('');
        }}
      />
      {rejeitado && (
        <InlineAlert variant="warning" onDismiss={() => setRejeitado(null)}>
          “{rejeitado}” não é um arquivo {atual.extensoes.join(', ')}.
        </InlineAlert>
      )}

      <div className="space-y-1.5">
        <label htmlFor={areaId} className="block text-xs font-extrabold uppercase tracking-widest text-muted-foreground">
          {formato === 'markdown' ? 'Ou cole o sumário em Markdown' : 'Ou cole o JSON da estrutura'}
        </label>
        <textarea
          id={areaId}
          value={texto}
          onChange={(event) => setTexto(event.target.value)}
          rows={12}
          spellCheck={false}
          aria-invalid={analise?.ok === false || undefined}
          placeholder={atual.placeholder}
          className="w-full rounded-xl border border-input bg-card p-4 font-mono text-xs text-foreground shadow-sm transition-colors duration-fast placeholder:text-muted-foreground hover:border-primary/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        />
      </div>

      {analise && !analise.ok && (
        <InlineAlert variant="error" title="A estrutura não pode ser importada">
          {analise.erro}
        </InlineAlert>
      )}

      {analise?.ok && (
        <section aria-label="Pré-visualização da estrutura" className="rounded-2xl border border-emerald-300 bg-emerald-50/60 p-5">
          <div className="flex items-start gap-3">
            <ListChecks className="mt-0.5 size-5 shrink-0 text-emerald-600" aria-hidden />
            <div className="min-w-0">
              <p className="text-xs font-extrabold uppercase tracking-widest text-emerald-800">Estrutura válida</p>
              <h3 className="text-lg font-extrabold text-foreground">{analise.resumo.titulo}</h3>
              <p className="text-xs text-muted-foreground">
                {analise.resumo.autor ? `${analise.resumo.autor} · ` : ''}orientação de {analise.resumo.orientador}
              </p>
            </div>
          </div>
          <dl className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
            {[
              ['Blocos', analise.resumo.blocos],
              ['Seções', analise.resumo.secoes],
              ['Dependências', analise.resumo.dependencias],
              ['Meta (páginas)', analise.resumo.metaPaginas],
            ].map(([rotulo, valor]) => (
              <div key={rotulo} className="rounded-lg border border-emerald-200 bg-card p-3 text-center">
                <dt className="font-mono text-[10px] font-bold uppercase tracking-widest text-muted-foreground">{rotulo}</dt>
                <dd className="font-mono text-xl font-extrabold text-foreground">{valor}</dd>
              </div>
            ))}
          </dl>
        </section>
      )}

      {errorMessage && (
        <InlineAlert variant="error" title="A API recusou a estrutura">
          {errorMessage}
        </InlineAlert>
      )}

      <TactileButton
        variant="action"
        size="lg"
        className="h-12 w-full sm:w-auto"
        disabled={!analise?.ok}
        loading={isImporting}
        leftIcon={<Rocket className="size-4" />}
        onClick={importar}
      >
        Importar trabalho
      </TactileButton>
    </div>
  );
};

TccImportPanel.displayName = 'TccImportPanel';
