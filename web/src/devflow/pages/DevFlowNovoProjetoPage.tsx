import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { FileJson, PackagePlus } from 'lucide-react';
import { criarProjeto, getListarProjetosQueryKey, importarBacklog } from '@/api/devflow/devflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { TextInput } from '@/components/atoms/TextInput/TextInput';
import { FormField } from '@/components/molecules/FormField/FormField';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { BacklogImportPanel } from '@/components/organisms/BacklogImportPanel/BacklogImportPanel';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { ensureOk, problemMessage } from '@/services/apiProblem';
import type { BacklogImportacao, ProjetoSoftware } from '@/types/devflow';
import { cn } from '@/utils/cn';

type Aba = 'importar' | 'vazio';

const ABAS: { id: Aba; rotulo: string; icone: React.ElementType }[] = [
  { id: 'importar', rotulo: 'Importar backlog (JSON)', icone: FileJson },
  { id: 'vazio', rotulo: 'Projeto vazio', icone: PackagePlus },
];

export const DevFlowNovoProjetoPage: React.FC = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [aba, setAba] = useState<Aba>('importar');
  const [descricao, setDescricao] = useState('');
  const [velocity, setVelocity] = useState('');
  const [repositorio, setRepositorio] = useState('');
  const [tentou, setTentou] = useState(false);

  const importacao = useMutation({
    mutationFn: async (backlog: BacklogImportacao) =>
      ensureOk(await importarBacklog(backlog as Parameters<typeof importarBacklog>[0])).data,
    onSuccess: async (resumo) => {
      await queryClient.invalidateQueries({ queryKey: getListarProjetosQueryKey() });
      if (resumo.projetoId) navigate(`/projetos/${resumo.projetoId}`);
    },
  });

  const criacao = useMutation({
    mutationFn: async (entrada: { descricao: string; velocityPontos: number; repositorio?: string }) =>
      ensureOk(await criarProjeto(entrada)).data as ProjetoSoftware,
    onSuccess: async (projeto) => {
      await queryClient.invalidateQueries({ queryKey: getListarProjetosQueryKey() });
      navigate(`/projetos/${projeto.id}`);
    },
  });

  const velocityNumero = Number(velocity);
  const erroDescricao = tentou && descricao.trim() === '' ? 'Informe a descrição do projeto.' : null;
  const erroVelocity =
    tentou && (!Number.isInteger(velocityNumero) || velocityNumero <= 0)
      ? 'A velocity deve ser um número inteiro maior que zero.'
      : null;

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="DevFlow · Novo projeto"
          title="Novo projeto de software"
          subtitle="Importe o backlog exportado em JSON ou crie um projeto vazio e cadastre os itens depois."
          onBack={() => navigate('/')}
          backLabel="Voltar aos projetos"
        />
      }
    >
      <div className="mx-auto max-w-3xl space-y-6 p-4 lg:p-8">
        <div role="tablist" aria-label="Como criar o projeto" className="grid grid-cols-1 gap-2 rounded-2xl border border-border bg-card p-2 shadow-sm sm:grid-cols-2">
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
            <BacklogImportPanel
              onImportar={(backlog) => importacao.mutate(backlog)}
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
              if (descricao.trim() === '' || !Number.isInteger(velocityNumero) || velocityNumero <= 0) return;
              criacao.mutate({
                descricao: descricao.trim(),
                velocityPontos: velocityNumero,
                repositorio: repositorio.trim() || undefined,
              });
            }}
          >
            <FormField label="Descrição" error={erroDescricao} required>
              {(field) => <TextInput {...field} value={descricao} onChange={(event) => setDescricao(event.target.value)} placeholder="Ex.: Portal de Autoatendimento" />}
            </FormField>
            <FormField label="Velocity (story points por sprint)" error={erroVelocity} required>
              {(field) => (
                <TextInput {...field} type="number" min={1} inputMode="numeric" className="font-mono" value={velocity} onChange={(event) => setVelocity(event.target.value)} />
              )}
            </FormField>
            <FormField label="Repositório" hint="Opcional. Ex.: github.com/empresa/projeto">
              {(field) => <TextInput {...field} className="font-mono" value={repositorio} onChange={(event) => setRepositorio(event.target.value)} />}
            </FormField>
            {criacao.isError && (
              <InlineAlert variant="error" title="Não foi possível criar o projeto">
                {problemMessage(criacao.error)}
              </InlineAlert>
            )}
            <TactileButton type="submit" variant="action" size="lg" className="h-12" loading={criacao.isPending} leftIcon={<PackagePlus className="size-4" />}>
              Criar projeto
            </TactileButton>
          </form>
        )}
      </div>
    </BlueprintLayout>
  );
};

export default DevFlowNovoProjetoPage;
