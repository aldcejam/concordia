import React, { useId, useMemo, useState } from 'react';
import { FileJson, ListChecks, Rocket } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { FileDropzone } from '@/components/molecules/FileDropzone/FileDropzone';
import { VerExemploArquivo } from '@/components/organisms/ExemploArquivoModal/ExemploArquivoModal';
import { EXEMPLO_BACKLOG_JSON } from '@/exemplos/exemplosImportacao';
import type { BacklogImportacao } from '@/types/devflow';
import { cn } from '@/utils/cn';
import { analisarBacklogJson } from '@/utils/devflow';

export interface BacklogImportPanelProps {
  onImportar: (backlog: BacklogImportacao) => void;
  isImporting?: boolean;
  errorMessage?: string | null;
  initialText?: string;
  className?: string;
}

export const BacklogImportPanel: React.FC<BacklogImportPanelProps> = ({
  onImportar,
  isImporting = false,
  errorMessage = null,
  initialText = '',
  className,
}) => {
  const areaId = useId();
  const [texto, setTexto] = useState(initialText);
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [lendo, setLendo] = useState(false);
  const [rejeitado, setRejeitado] = useState<string | null>(null);

  const analise = useMemo(() => (texto.trim() === '' ? null : analisarBacklogJson(texto)), [texto]);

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

  return (
    <div className={cn('space-y-5', className)}>
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-dashed border-border bg-muted/30 px-4 py-3">
        <p className="text-xs text-muted-foreground">Não sabe como montar o JSON? Veja um backlog completo, campo a campo.</p>
        <VerExemploArquivo
          exemplos={[EXEMPLO_BACKLOG_JSON]}
          onUsar={(exemplo) => {
            if (exemplo.conteudo.tipo !== 'texto') return;
            setArquivo(null);
            setRejeitado(null);
            setTexto(exemplo.conteudo.texto);
          }}
        />
      </div>
      <FileDropzone
        accept={['.json']}
        file={arquivo}
        loading={lendo}
        loadingLabel="Lendo arquivo…"
        title="Arraste o JSON do backlog aqui"
        onFileSelected={(selecionado) => void lerArquivo(selecionado)}
        onRejected={(recusado) => setRejeitado(recusado.name)}
        onClear={() => {
          setArquivo(null);
          setTexto('');
        }}
      />
      {rejeitado && (
        <InlineAlert variant="warning" onDismiss={() => setRejeitado(null)}>
          “{rejeitado}” não é um arquivo .json. Envie o backlog exportado em JSON.
        </InlineAlert>
      )}

      <div className="space-y-1.5">
        <label htmlFor={areaId} className="block text-xs font-extrabold uppercase tracking-widest text-muted-foreground">
          Ou cole o JSON do backlog
        </label>
        <textarea
          id={areaId}
          value={texto}
          onChange={(event) => setTexto(event.target.value)}
          rows={10}
          spellCheck={false}
          aria-invalid={analise?.ok === false || undefined}
          placeholder='{ "nome": "…", "velocityPontos": 34, "epicos": [ … ] }'
          className="w-full rounded-xl border border-input bg-card p-4 font-mono text-xs text-foreground shadow-sm transition-colors duration-fast placeholder:text-muted-foreground hover:border-primary/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        />
      </div>

      {analise && !analise.ok && (
        <InlineAlert variant="error" title="O backlog não pode ser importado">
          {analise.erro}
        </InlineAlert>
      )}

      {analise?.ok && (
        <section aria-label="Pré-visualização do backlog" className="rounded-2xl border border-emerald-300 bg-emerald-50/60 p-5">
          <div className="flex items-start gap-3">
            <ListChecks className="mt-0.5 size-5 shrink-0 text-emerald-600" aria-hidden />
            <div className="min-w-0">
              <p className="text-xs font-extrabold uppercase tracking-widest text-emerald-800">Backlog válido</p>
              <h3 className="text-lg font-extrabold text-foreground">{analise.resumo.nome}</h3>
              <p className="font-mono text-xs text-muted-foreground">
                Velocity {analise.resumo.velocityPontos} SP
                {analise.resumo.repositorio ? ` · ${analise.resumo.repositorio}` : ''}
              </p>
            </div>
          </div>
          <dl className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
            {[
              ['Épicos', analise.resumo.epicos],
              ['Itens', analise.resumo.itens],
              ['Dependências', analise.resumo.dependencias],
              ['Story points', analise.resumo.storyPoints],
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
        <InlineAlert variant="error" title="A API recusou o backlog">
          {errorMessage}
        </InlineAlert>
      )}

      <TactileButton
        variant="action"
        size="lg"
        className="h-12 w-full sm:w-auto"
        disabled={!analise?.ok}
        loading={isImporting}
        leftIcon={analise?.ok ? <Rocket className="size-4" /> : <FileJson className="size-4" />}
        onClick={() => analise?.ok && onImportar(analise.backlog)}
      >
        Importar backlog
      </TactileButton>
    </div>
  );
};

BacklogImportPanel.displayName = 'BacklogImportPanel';
