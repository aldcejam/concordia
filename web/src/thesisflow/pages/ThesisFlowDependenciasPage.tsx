import React, { useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Map as MapIcon, RefreshCw } from 'lucide-react';
import {
  criarDependenciaPesquisa,
  getBuscarProjetoPesquisaPorIdQueryKey,
  getListarCapitulosPesquisaQueryKey,
  getListarDependenciasPesquisaQueryKey,
  useBuscarProjetoPesquisaPorId,
  useListarCapitulosPesquisa,
  useListarDependenciasPesquisa,
} from '@/api/thesisflow/thesisflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { BacklogDependencyForm, type NovaDependenciaBacklog } from '@/components/organisms/BacklogDependencyForm/BacklogDependencyForm';
import { DependencyTable } from '@/components/organisms/DependencyTable/DependencyTable';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { ensureOk, problemMessage } from '@/services/apiProblem';
import type { DependenciaListada } from '@/types/dependencias';
import type { DependenciaPesquisa, ProjetoPesquisa, SecaoPesquisa } from '@/types/thesisflow';
import { corpoOk, erroDaConsulta } from '@/utils/thesisflow';

const SEM_SECOES: SecaoPesquisa[] = [];
const SEM_DEPENDENCIAS: DependenciaPesquisa[] = [];

const TEXTOS_FORMULARIO = {
  selecione: 'Selecione uma seção…',
  faltaPredecessora: 'Escolha a seção predecessora.',
  faltaSucessora: 'Escolha a seção sucessora.',
  mesmoItem: 'Uma seção não pode depender de si mesma.',
  acao: 'Vincular seções',
};

export const ThesisFlowDependenciasPage: React.FC = () => {
  const { projetoId = '' } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [erroVinculo, setErroVinculo] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);

  const habilitada = { query: { enabled: Boolean(projetoId) } };
  const projetoQuery = useBuscarProjetoPesquisaPorId(projetoId, habilitada);
  const secoesQuery = useListarCapitulosPesquisa(projetoId, habilitada);
  const dependenciasQuery = useListarDependenciasPesquisa(projetoId, habilitada);

  const projeto = corpoOk<ProjetoPesquisa>(projetoQuery.data);
  const secoes = corpoOk<SecaoPesquisa[]>(secoesQuery.data) ?? SEM_SECOES;
  const dependencias = corpoOk<DependenciaPesquisa[]>(dependenciasQuery.data) ?? SEM_DEPENDENCIAS;

  const carregando = projetoQuery.isLoading || secoesQuery.isLoading || dependenciasQuery.isLoading;
  const erro = erroDaConsulta(projetoQuery) ?? erroDaConsulta(secoesQuery) ?? erroDaConsulta(dependenciasQuery);

  const opcoes = useMemo(() => secoes.map((secao) => ({ id: secao.id, chave: secao.codigo, titulo: secao.titulo })), [secoes]);

  const linhas: DependenciaListada[] = useMemo(() => {
    const porId = new Map(secoes.map((secao) => [secao.id, secao]));
    return dependencias.map((dependencia) => {
      const predecessora = porId.get(dependencia.idPredecessora);
      const sucessora = porId.get(dependencia.idSucessora);
      return {
        id: dependencia.id,
        predecessora: { id: dependencia.idPredecessora, codigoEap: predecessora?.codigo ?? dependencia.predecessora, nome: predecessora?.titulo },
        sucessora: { id: dependencia.idSucessora, codigoEap: sucessora?.codigo ?? dependencia.sucessora, nome: sucessora?.titulo },
        tipo: dependencia.tipo,
        obrigatoria: dependencia.obrigatoria,
        satisfeita: dependencia.tipo === 'II' ? (predecessora?.quantidadeExecutada ?? 0) > 0 : (predecessora?.percentualAtual ?? 0) >= 100,
      };
    });
  }, [dependencias, secoes]);

  const criacao = useMutation({
    mutationFn: async (entrada: NovaDependenciaBacklog) => ensureOk(await criarDependenciaPesquisa(projetoId, entrada)).data as DependenciaPesquisa,
    onMutate: () => {
      setErroVinculo(null);
      setSucesso(null);
    },
    onSuccess: async (criada) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: getListarDependenciasPesquisaQueryKey(projetoId) }),
        queryClient.invalidateQueries({ queryKey: getListarCapitulosPesquisaQueryKey(projetoId) }),
        queryClient.invalidateQueries({ queryKey: getBuscarProjetoPesquisaPorIdQueryKey(projetoId) }),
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
          eyebrow="ThesisFlow · Dependências entre seções"
          title={projeto?.titulo ?? 'Dependências do trabalho'}
          subtitle="Defina quais seções precisam terminar (FI), iniciar (II) ou terminar juntas (FF) antes de outras. Ciclos são bloqueados."
          onBack={voltarParaTrilha}
          backLabel="Voltar para a trilha"
          stats={
            carregando || erro
              ? undefined
              : [
                  { label: 'Seções', value: secoes.length },
                  { label: 'Vínculos', value: dependencias.length },
                  { label: 'Bloqueadas', value: secoes.filter((secao) => secao.bloqueada).length, tone: 'warning' },
                  { label: 'Liberadas', value: secoes.filter((secao) => !secao.bloqueada).length, tone: 'gold' },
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
          <InlineAlert variant="error" title="Não foi possível carregar as seções">
            <p>{problemMessage(erro)}</p>
            <TactileButton
              variant="outline"
              size="sm"
              className="mt-3"
              onClick={() => void Promise.all([projetoQuery.refetch(), secoesQuery.refetch(), dependenciasQuery.refetch()])}
              leftIcon={<RefreshCw className="size-3.5" />}
            >
              Tentar novamente
            </TactileButton>
          </InlineAlert>
        )}

        {!carregando && erro === undefined && secoes.length < 2 && (
          <div role="status" className="rounded-2xl border border-dashed border-border bg-card/80 p-10 text-center">
            <h2 className="text-lg font-extrabold text-foreground">São necessárias ao menos duas seções</h2>
            <p className="mt-1 text-sm text-muted-foreground">Importe a estrutura do trabalho antes de configurar dependências.</p>
            <TactileButton className="mt-5" variant="action" onClick={voltarParaTrilha}>
              Voltar para a trilha
            </TactileButton>
          </div>
        )}

        {!carregando && erro === undefined && secoes.length >= 2 && (
          <>
            {sucesso && (
              <InlineAlert variant="success" onDismiss={() => setSucesso(null)}>
                {sucesso}
              </InlineAlert>
            )}
            <BacklogDependencyForm
              itens={opcoes}
              textos={TEXTOS_FORMULARIO}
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
                  description: 'Vincule duas seções acima — por exemplo, a coleta de campo depois do parecer do comitê de ética.',
                }}
              />
            </section>
          </>
        )}
      </div>
    </BlueprintLayout>
  );
};

export default ThesisFlowDependenciasPage;
