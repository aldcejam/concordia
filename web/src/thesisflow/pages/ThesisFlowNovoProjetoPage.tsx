import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { FileUp, PackagePlus } from 'lucide-react';
import {
  criarProjetoPesquisa,
  getListarProjetosPesquisaQueryKey,
  importarEstruturaTccJson,
  importarSumarioTccMarkdown,
} from '@/api/thesisflow/thesisflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { TextInput } from '@/components/atoms/TextInput/TextInput';
import { FormField } from '@/components/molecules/FormField/FormField';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { TccImportPanel, type ImportacaoTcc } from '@/components/organisms/TccImportPanel/TccImportPanel';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { ensureOk, problemMessage } from '@/services/apiProblem';
import type { ProjetoPesquisa } from '@/types/thesisflow';
import { cn } from '@/utils/cn';

type Aba = 'importar' | 'vazio';

const ABAS: { id: Aba; rotulo: string; icone: React.ElementType }[] = [
  { id: 'importar', rotulo: 'Importar estrutura', icone: FileUp },
  { id: 'vazio', rotulo: 'Trabalho vazio', icone: PackagePlus },
];

export const ThesisFlowNovoProjetoPage: React.FC = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [aba, setAba] = useState<Aba>('importar');
  const [titulo, setTitulo] = useState('');
  const [autor, setAutor] = useState('');
  const [orientador, setOrientador] = useState('');
  const [programa, setPrograma] = useState('');
  const [tentou, setTentou] = useState(false);

  const importacao = useMutation({
    mutationFn: async (entrada: ImportacaoTcc) =>
      entrada.formato === 'markdown'
        ? ensureOk(await importarSumarioTccMarkdown({ conteudo: entrada.conteudo })).data
        : ensureOk(await importarEstruturaTccJson(entrada.estrutura as Parameters<typeof importarEstruturaTccJson>[0])).data,
    onSuccess: async (resumo) => {
      await queryClient.invalidateQueries({ queryKey: getListarProjetosPesquisaQueryKey() });
      if (resumo.projetoId) navigate(`/projetos/${resumo.projetoId}`);
    },
  });

  const criacao = useMutation({
    mutationFn: async (entrada: { titulo: string; orientador: string; autor?: string; programa?: string }) =>
      ensureOk(await criarProjetoPesquisa(entrada)).data as ProjetoPesquisa,
    onSuccess: async (projeto) => {
      await queryClient.invalidateQueries({ queryKey: getListarProjetosPesquisaQueryKey() });
      navigate(`/projetos/${projeto.id}`);
    },
  });

  const erroTitulo = tentou && titulo.trim() === '' ? 'Informe o título do trabalho.' : null;
  const erroOrientador = tentou && orientador.trim() === '' ? 'Informe o orientador.' : null;

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="ThesisFlow · Novo trabalho"
          title="Novo trabalho acadêmico"
          subtitle="Importe o sumário com metas de páginas e dependências, ou crie um trabalho vazio e monte a estrutura depois."
          onBack={() => navigate('/')}
          backLabel="Voltar aos trabalhos"
        />
      }
    >
      <div className="mx-auto max-w-3xl space-y-6 p-4 lg:p-8">
        <div role="tablist" aria-label="Como criar o trabalho" className="grid grid-cols-1 gap-2 rounded-2xl border border-border bg-card p-2 shadow-sm sm:grid-cols-2">
          {ABAS.map(({ id, rotulo, icone: Icone }) => (
            <button
              key={id}
              type="button"
              role="tab"
              id={`aba-${id}`}
              aria-selected={aba === id}
              aria-controls={`painel-${id}`}
              onClick={() => setAba(id)}
              className={cn(
                'inline-flex min-h-12 items-center justify-center gap-2 rounded-xl px-4 text-sm font-extrabold transition-colors duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                aba === id ? 'bg-primary text-primary-foreground shadow-tactile' : 'text-muted-foreground hover:bg-muted',
              )}
            >
              <Icone className="size-4" aria-hidden />
              {rotulo}
            </button>
          ))}
        </div>

        {aba === 'importar' && (
          <div role="tabpanel" id="painel-importar" aria-labelledby="aba-importar">
            <TccImportPanel
              onImportar={(entrada) => importacao.mutate(entrada)}
              isImporting={importacao.isPending}
              errorMessage={importacao.isError ? problemMessage(importacao.error) : null}
            />
          </div>
        )}

        {aba === 'vazio' && (
          <form
            role="tabpanel"
            id="painel-vazio"
            aria-labelledby="aba-vazio"
            noValidate
            className="space-y-4 rounded-2xl border border-border bg-card p-6 shadow-sm"
            onSubmit={(event) => {
              event.preventDefault();
              setTentou(true);
              if (titulo.trim() === '' || orientador.trim() === '') return;
              criacao.mutate({
                titulo: titulo.trim(),
                orientador: orientador.trim(),
                autor: autor.trim() || undefined,
                programa: programa.trim() || undefined,
              });
            }}
          >
            <FormField label="Título" error={erroTitulo} required>
              {(field) => <TextInput {...field} value={titulo} onChange={(event) => setTitulo(event.target.value)} placeholder="Ex.: Avaliação empírica de frameworks" />}
            </FormField>
            <FormField label="Orientador" error={erroOrientador} required>
              {(field) => <TextInput {...field} value={orientador} onChange={(event) => setOrientador(event.target.value)} />}
            </FormField>
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField label="Autor" hint="Opcional.">
                {(field) => <TextInput {...field} value={autor} onChange={(event) => setAutor(event.target.value)} />}
              </FormField>
              <FormField label="Programa" hint="Opcional. Ex.: PPgSC / DIMAp-UFRN">
                {(field) => <TextInput {...field} value={programa} onChange={(event) => setPrograma(event.target.value)} />}
              </FormField>
            </div>
            {criacao.isError && (
              <InlineAlert variant="error" title="Não foi possível criar o trabalho">
                {problemMessage(criacao.error)}
              </InlineAlert>
            )}
            <TactileButton type="submit" variant="action" size="lg" className="h-12" loading={criacao.isPending} leftIcon={<PackagePlus className="size-4" />}>
              Criar trabalho
            </TactileButton>
          </form>
        )}
      </div>
    </BlueprintLayout>
  );
};

export default ThesisFlowNovoProjetoPage;
