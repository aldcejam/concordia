import React, { useState } from 'react';
import { Link2 } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { SelectInput } from '@/components/atoms/SelectInput/SelectInput';
import { TactileButton } from '@/components/atoms/TactileButton';
import { FormField } from '@/components/molecules/FormField/FormField';
import { TIPOS_DEPENDENCIA } from '@/types/dependencias';
import type { BacklogItem, TipoDependenciaBacklog } from '@/types/devflow';
import { cn } from '@/utils/cn';

export interface NovaDependenciaBacklog {
  idPredecessora: string;
  idSucessora: string;
  tipo: TipoDependenciaBacklog;
  obrigatoria: boolean;
}

export interface BacklogDependencyFormTextos {
  selecione: string;
  faltaPredecessora: string;
  faltaSucessora: string;
  mesmoItem: string;
  acao: string;
}

const TEXTOS_BACKLOG: BacklogDependencyFormTextos = {
  selecione: 'Selecione um item…',
  faltaPredecessora: 'Escolha o item predecessor.',
  faltaSucessora: 'Escolha o item sucessor.',
  mesmoItem: 'Um item não pode depender de si mesmo.',
  acao: 'Vincular itens',
};

export interface BacklogDependencyFormProps {
  itens: Pick<BacklogItem, 'id' | 'chave' | 'titulo'>[];
  textos?: Partial<BacklogDependencyFormTextos>;
  onSubmit: (dependencia: NovaDependenciaBacklog) => void;
  isSubmitting?: boolean;
  errorMessage?: string | null;
  onDismissError?: () => void;
  className?: string;
}

const TIPOS = (Object.keys(TIPOS_DEPENDENCIA) as TipoDependenciaBacklog[]).map((tipo) => ({
  value: tipo,
  label: `${tipo} — ${TIPOS_DEPENDENCIA[tipo].nome}`,
}));

export const BacklogDependencyForm: React.FC<BacklogDependencyFormProps> = ({
  itens,
  textos,
  onSubmit,
  isSubmitting = false,
  errorMessage = null,
  onDismissError,
  className,
}) => {
  const t = { ...TEXTOS_BACKLOG, ...textos };
  const [predecessora, setPredecessora] = useState('');
  const [sucessora, setSucessora] = useState('');
  const [tipo, setTipo] = useState<TipoDependenciaBacklog>('FI');
  const [obrigatoria, setObrigatoria] = useState(true);
  const [tentou, setTentou] = useState(false);

  const opcoes = [
    { value: '', label: t.selecione },
    ...itens.map((item) => ({ value: item.id, label: `${item.chave} · ${item.titulo}` })),
  ];
  const erroPredecessora = tentou && !predecessora ? t.faltaPredecessora : null;
  const erroSucessora = tentou && !sucessora ? t.faltaSucessora : null;
  const mesmoItem = predecessora !== '' && predecessora === sucessora;

  return (
    <form
      noValidate
      aria-label="Nova dependência"
      className={cn('space-y-4 rounded-2xl border border-border bg-card p-5 shadow-sm', className)}
      onSubmit={(event) => {
        event.preventDefault();
        setTentou(true);
        if (!predecessora || !sucessora || mesmoItem) return;
        onSubmit({ idPredecessora: predecessora, idSucessora: sucessora, tipo, obrigatoria });
      }}
    >
      <h2 className="text-sm font-extrabold uppercase tracking-widest text-muted-foreground">Nova dependência</h2>
      <div className="grid gap-4 md:grid-cols-2">
        <FormField label="Predecessora (precisa vir antes)" error={erroPredecessora} required>
          {(field) => <SelectInput {...field} options={opcoes} value={predecessora} onChange={(event) => setPredecessora(event.target.value)} />}
        </FormField>
        <FormField label="Sucessora (depende da predecessora)" error={erroSucessora ?? (mesmoItem ? t.mesmoItem : null)} required>
          {(field) => (
            <SelectInput {...field} invalid={field.invalid || mesmoItem} options={opcoes} value={sucessora} onChange={(event) => setSucessora(event.target.value)} />
          )}
        </FormField>
        <FormField label="Tipo" hint={TIPOS_DEPENDENCIA[tipo].descricao}>
          {(field) => (
            <SelectInput {...field} options={TIPOS} value={tipo} onChange={(event) => setTipo(event.target.value as TipoDependenciaBacklog)} />
          )}
        </FormField>
        <label className="flex min-h-12 cursor-pointer items-center gap-3 self-end text-sm font-bold text-foreground">
          <input
            type="checkbox"
            checked={obrigatoria}
            onChange={(event) => setObrigatoria(event.target.checked)}
            className="size-5 rounded border-input accent-[var(--primary)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          />
          Dependência obrigatória
        </label>
      </div>

      {errorMessage && (
        <InlineAlert variant="error" title="Não foi possível criar a dependência" onDismiss={onDismissError}>
          {errorMessage}
        </InlineAlert>
      )}

      <TactileButton type="submit" variant="primary" size="lg" className="h-12" loading={isSubmitting} leftIcon={<Link2 className="size-4" />}>
        {t.acao}
      </TactileButton>
    </form>
  );
};

BacklogDependencyForm.displayName = 'BacklogDependencyForm';
