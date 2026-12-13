import React, { useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Map as MapIcon, RefreshCw } from 'lucide-react';
import {
  criarDependenciaBacklog,
  getBuscarProjetoPorIdQueryKey,
  getListarDependenciasBacklogQueryKey,
  getListarItensQueryKey,
  useBuscarProjetoPorId,
  useListarDependenciasBacklog,
  useListarItens,
} from '@/api/devflow/devflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { BacklogDependencyForm, type NovaDependenciaBacklog } from '@/components/organisms/BacklogDependencyForm/BacklogDependencyForm';
import { DependencyTable } from '@/components/organisms/DependencyTable/DependencyTable';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { ensureOk, problemMessage } from '@/services/apiProblem';
import type { DependenciaListada } from '@/types/dependencias';
import type { BacklogItem, DependenciaBacklog, ProjetoSoftware } from '@/types/devflow';
import { corpoOk, erroDaConsulta } from '@/utils/devflow';

const SEM_ITENS: BacklogItem[] = [];
const SEM_DEPENDENCIAS: DependenciaBacklog[] = [];

export const DevFlowDependenciasPage: React.FC = () => {
  const { projetoId = '' } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [erroVinculo, setErroVinculo] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);

  const habilitada = { query: { enabled: Boolean(projetoId) } };
  const projetoQuery = useBuscarProjetoPorId(projetoId, habilitada);
  const itensQuery = useListarItens(projetoId, habilitada);
  const dependenciasQuery = useListarDependenciasBacklog(projetoId, habilitada);

  const projeto = corpoOk<ProjetoSoftware>(projetoQuery.data);
  const itens = corpoOk<BacklogItem[]>(itensQuery.data) ?? SEM_ITENS;
  const dependencias = corpoOk<DependenciaBacklog[]>(dependenciasQuery.data) ?? SEM_DEPENDENCIAS;

  const carregando = projetoQuery.isLoading || itensQuery.isLoading || dependenciasQuery.isLoading;
  const erro = erroDaConsulta(projetoQuery) ?? erroDaConsulta(itensQuery) ?? erroDaConsulta(dependenciasQuery);

  const linhas: DependenciaListada[] = useMemo(() => {
    const porId = new Map(itens.map((item) => [item.id, item]));
    return dependencias.map((dependencia) => {
      const predecessora = porId.get(dependencia.idPredecessora);
      const sucessora = porId.get(dependencia.idSucessora);
      return {
        id: dependencia.id,
        predecessora: { id: dependencia.idPredecessora, codigoEap: predecessora?.chave ?? dependencia.predecessora, nome: predecessora?.titulo },
        sucessora: { id: dependencia.idSucessora, codigoEap: sucessora?.chave ?? dependencia.sucessora, nome: sucessora?.titulo },
        tipo: dependencia.tipo,
        obrigatoria: dependencia.obrigatoria,
        satisfeita: dependencia.tipo === 'II' ? (predecessora?.horasConsumidas ?? 0) > 0 : (predecessora?.percentualAtual ?? 0) >= 100,
      };
    });
  }, [dependencias, itens]);

  const criacao = useMutation({
    mutationFn: async (entrada: NovaDependenciaBacklog) => ensureOk(await criarDependenciaBacklog(projetoId, entrada)).data as DependenciaBacklog,
    onMutate: () => {
      setErroVinculo(null);
      setSucesso(null);
    },
    onSuccess: async (criada) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: getListarDependenciasBacklogQueryKey(projetoId) }),
        queryClient.invalidateQueries({ queryKey: getListarItensQueryKey(projetoId) }),
        queryClient.invalidateQueries({ queryKey: getBuscarProjetoPorIdQueryKey(projetoId) }),
      ]);
      setSucesso(`${criada.sucessora} agora depende de ${criada.predecessora} (${criada.tipo}).`);
    },
    onError: (error) => setErroVinculo(problemMessage(error)),
  });

  const voltarParaTrilha = () => navigate(`/projetos/${projetoId}`);

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="DevFlow · Dependências do backlog"
          title={projeto?.descricao ?? 'Dependências do backlog'}
          subtitle="Defina quais itens precisam terminar (FI), iniciar (II) ou terminar juntos (FF) antes de outros. Ciclos são bloqueados."
          onBack={voltarParaTrilha}
          backLabel="Voltar para a trilha"
          stats={
            carregando || erro
              ? undefined
              : [
                  { label: 'Itens', value: itens.length },
                  { label: 'Vínculos', value: dependencias.length },
                  { label: 'Bloqueados', value: itens.filter((item) => item.bloqueada).length, tone: 'warning' },
                  { label: 'Liberados', value: itens.filter((item) => !item.bloqueada).length, tone: 'gold' },
                ]
          }
          actions={
            <TactileButton variant="action" onClick={voltarParaTrilha} leftIcon={<MapIcon className="size-4" />}>
              Ver trilha
            </TactileButton>
          }
        />
      }
    >
      <div className="mx-auto max-w-6xl space-y-6 p-4 lg:p-8">
        {carregando && (
          <div className="space-y-4" aria-busy="true" aria-label="Carregando dependências">
            <div className="h-64 animate-pulse rounded-2xl border border-border bg-card/70" />
            <div className="h-48 animate-pulse rounded-2xl border border-border bg-card/70" />
          </div>
        )}

        {!carregando && erro !== undefined && (
          <InlineAlert variant="error" title="Não foi possível carregar o backlog">
            <p>{problemMessage(erro)}</p>
            <TactileButton
              variant="outline"
              size="sm"
              className="mt-3"
              onClick={() => void Promise.all([projetoQuery.refetch(), itensQuery.refetch(), dependenciasQuery.refetch()])}
              leftIcon={<RefreshCw className="size-3.5" />}
            >
              Tentar novamente
            </TactileButton>
          </InlineAlert>
        )}

        {!carregando && erro === undefined && itens.length < 2 && (
          <div role="status" className="rounded-2xl border border-dashed border-border bg-card/80 p-10 text-center">
            <h2 className="text-lg font-extrabold text-foreground">São necessários ao menos dois itens</h2>
            <p className="mt-1 text-sm text-muted-foreground">Importe ou cadastre itens no backlog antes de configurar dependências.</p>
            <TactileButton className="mt-5" variant="action" onClick={voltarParaTrilha}>
              Voltar para a trilha
            </TactileButton>
          </div>
        )}

        {!carregando && erro === undefined && itens.length >= 2 && (
          <>
            {sucesso && (
              <InlineAlert variant="success" onDismiss={() => setSucesso(null)}>
                {sucesso}
              </InlineAlert>
            )}
            <BacklogDependencyForm
              itens={itens}
              onSubmit={(entrada) => criacao.mutate(entrada)}
              isSubmitting={criacao.isPending}
              errorMessage={erroVinculo}
              onDismissError={() => setErroVinculo(null)}
            />
            <section aria-labelledby="matriz-title" className="space-y-3">
              <h2 id="matriz-title" className="text-sm font-extrabold uppercase tracking-widest text-muted-foreground">
                Matriz de dependências ({dependencias.length})
              </h2>
              <DependencyTable
                dependencias={linhas}
                emptyState={{
                  title: 'Nenhuma dependência configurada',
                  description: 'Vincule dois itens acima para controlar a ordem de execução do sprint.',
                }}
              />
            </section>
          </>
        )}
      </div>
    </BlueprintLayout>
  );
};

export default DevFlowDependenciasPage;
