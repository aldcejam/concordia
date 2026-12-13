import React, { useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Network } from 'lucide-react';
import {
  analisarAtrasoSprint,
  aplicarAdiantamento,
  apontarHoras,
  atualizarCriterios,
  getBuscarProjetoPorIdQueryKey,
  getListarEpicosQueryKey,
  getListarItensQueryKey,
  getListarProjetosQueryKey,
  useBuscarProjetoPorId,
  useListarEpicos,
  useListarItens,
} from '@/api/devflow/devflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { SugestaoAtrasoModal } from '@/components/molecules/SugestaoAtrasoModal';
import type { AnaliseAtrasoResult, SugestaoItem } from '@/components/molecules/SugestaoAtrasoModal';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { BacklogItemDrawer } from '@/components/organisms/BacklogItemDrawer/BacklogItemDrawer';
import { SprintTrail } from '@/components/organisms/SprintTrail/SprintTrail';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { ensureOk, problemMessage } from '@/services/apiProblem';
import type {
  AnaliseAtrasoSprint,
  ApontamentoValores,
  BacklogItem,
  Epico,
  ProjetoSoftware,
} from '@/types/devflow';
import { corpoOk, erroDaConsulta, estadoDoItem, formatPercentual } from '@/utils/devflow';

const SEM_EPICOS: Epico[] = [];
const SEM_ITENS: BacklogItem[] = [];

function paraAnaliseDoModal(analise: AnaliseAtrasoSprint): AnaliseAtrasoResult {
  return {
    etapaAtrasadaId: analise.itemAtrasadoId,
    etapaAtrasadaCodigo: analise.itemAtrasadoChave,
    etapaAtrasadaNome: analise.itemAtrasadoTitulo,
    motivo: analise.motivo,
    diasAtraso: analise.diasAtraso,
    mensagem: analise.parecer ?? undefined,
    sugestoes: analise.sugestoes.map((sugestao) => ({
      etapaId: sugestao.itemId,
      codigoEap: sugestao.chave,
      nome: sugestao.titulo,
      justificativa: sugestao.justificativa,
    })),
  };
}

const TEXTOS_MODAL = {
  titulo: 'Reprogramação do sprint',
  entidade: 'Item',
  secaoOpcoes: 'Itens candidatos ao adiantamento',
  acaoAdiantar: 'Adiantar este item',
  motivoInicial: '',
};

export const DevFlowTrilhaPage: React.FC = () => {
  const { projetoId = '' } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [itemSelecionadoId, setItemSelecionadoId] = useState<string | null>(null);
  const [itemEmAtrasoId, setItemEmAtrasoId] = useState<string | null>(null);
  const [adiantaveis, setAdiantaveis] = useState<ReadonlySet<string>>(new Set());
  const [mensagem, setMensagem] = useState<string | null>(null);
  const [erroAdiantamento, setErroAdiantamento] = useState<string | null>(null);

  const habilitada = { query: { enabled: Boolean(projetoId) } };
  const projetoQuery = useBuscarProjetoPorId(projetoId, habilitada);
  const epicosQuery = useListarEpicos(projetoId, habilitada);
  const itensQuery = useListarItens(projetoId, habilitada);

  const projeto = corpoOk<ProjetoSoftware>(projetoQuery.data);
  const epicos = corpoOk<Epico[]>(epicosQuery.data) ?? SEM_EPICOS;
  const itens = corpoOk<BacklogItem[]>(itensQuery.data) ?? SEM_ITENS;

  const carregando = projetoQuery.isLoading || epicosQuery.isLoading || itensQuery.isLoading;
  const erro = erroDaConsulta(projetoQuery) ?? erroDaConsulta(epicosQuery) ?? erroDaConsulta(itensQuery);
  const projetoNaoEncontrado = (projetoQuery.data as { status: number } | undefined)?.status === 404;

  const itemSelecionado = itens.find((item) => item.id === itemSelecionadoId) ?? null;
  const itemEmAtraso = itens.find((item) => item.id === itemEmAtrasoId) ?? null;

  const resumo = useMemo(
    () => ({
      concluidos: itens.filter((item) => item.percentualAtual >= 100).length,
      bloqueados: itens.filter((item) => item.bloqueada && item.percentualAtual < 100).length,
    }),
    [itens],
  );

  const atualizar = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: getBuscarProjetoPorIdQueryKey(projetoId) }),
      queryClient.invalidateQueries({ queryKey: getListarEpicosQueryKey(projetoId) }),
      queryClient.invalidateQueries({ queryKey: getListarItensQueryKey(projetoId) }),
      queryClient.invalidateQueries({ queryKey: getListarProjetosQueryKey() }),
    ]);

  const apontamento = useMutation({
    mutationFn: async ({ itemId, valores }: { itemId: string; valores: ApontamentoValores }) =>
      ensureOk(await apontarHoras(projetoId, itemId, valores)).data,
    onSuccess: atualizar,
  });

  const criterios = useMutation({
    mutationFn: async ({ itemId, atendidos }: { itemId: string; atendidos: boolean }) =>
      ensureOk(await atualizarCriterios(projetoId, itemId, { atendidos })).data,
    onSuccess: atualizar,
  });

  const adiantamento = useMutation({
    mutationFn: async ({ atrasadoId, adiantadoId }: { atrasadoId: string; adiantadoId: string }) =>
      ensureOk(await aplicarAdiantamento(projetoId, { itemAtrasadoId: atrasadoId, itemAdiantadoId: adiantadoId })).data,
    onSuccess: async (_, { adiantadoId }) => {
      setAdiantaveis(new Set([adiantadoId]));
      await atualizar();
    },
    onError: (error) => setErroAdiantamento(problemMessage(error)),
  });

  const analisar = async ({ id, motivo, diasAtraso }: { id: string; motivo: string; diasAtraso: number }) => {
    const analise = ensureOk(await analisarAtrasoSprint(projetoId, { itemId: id, motivo, diasAtraso })).data as AnaliseAtrasoSprint;
    return paraAnaliseDoModal(analise);
  };

  const escolherSugestao = (sugestao: SugestaoItem, resultado: AnaliseAtrasoResult) => {
    setErroAdiantamento(null);
    setMensagem(null);
    adiantamento.mutate(
      { atrasadoId: resultado.etapaAtrasadaId, adiantadoId: sugestao.etapaId },
      {
        onSuccess: () =>
          setMensagem(
            `${sugestao.codigoEap} foi adiantado para logo após ${resultado.etapaAtrasadaCodigo}. O item aparece em dourado na trilha.`,
          ),
      },
    );
  };

  const voltar = () => navigate('/');
  const mensagemErro = erro !== undefined ? (projetoNaoEncontrado ? 'O projeto informado não existe ou foi removido.' : problemMessage(erro)) : null;
  const refazer = () => void Promise.all([projetoQuery.refetch(), epicosQuery.refetch(), itensQuery.refetch()]);

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow={projeto?.repositorio ? `DevFlow · ${projeto.repositorio}` : 'DevFlow · Trilha do sprint'}
          title={projeto?.descricao ?? 'Trilha do sprint'}
          subtitle="Clique em um item para apontar horas, atender critérios de aceite ou reportar atraso."
          onBack={voltar}
          backLabel="Voltar aos projetos"
          stats={
            projeto && !erro
              ? [
                  { label: 'Progresso', value: formatPercentual(projeto.progresso) },
                  { label: 'Story points', value: projeto.totalStoryPoints },
                  { label: 'Velocity', value: `${projeto.velocityPontos} SP` },
                  { label: 'Bloqueados', value: resumo.bloqueados, tone: 'warning' },
                ]
              : undefined
          }
          actions={
            <TactileButton
              variant="action"
              onClick={() => navigate(`/projetos/${projetoId}/dependencias`)}
              leftIcon={<Network className="size-4" />}
            >
              Dependências
            </TactileButton>
          }
        />
      }
    >
      {(mensagem || erroAdiantamento) && (
        <div className="mx-auto max-w-3xl px-4 pt-6">
          {mensagem && (
            <InlineAlert variant="success" onDismiss={() => setMensagem(null)}>
              {mensagem}
            </InlineAlert>
          )}
          {erroAdiantamento && (
            <InlineAlert variant="error" title="Não foi possível aplicar o adiantamento" onDismiss={() => setErroAdiantamento(null)}>
              {erroAdiantamento}
            </InlineAlert>
          )}
        </div>
      )}

      <SprintTrail
        epicos={epicos}
        itens={itens}
        adiantaveisIds={adiantaveis}
        selectedItemId={itemSelecionadoId}
        onSelectItem={(item) => setItemSelecionadoId(item.id)}
        isLoading={carregando}
        errorMessage={mensagemErro}
        onRetry={refazer}
      />

      <BacklogItemDrawer
        isOpen={itemSelecionado !== null && itemEmAtrasoId === null}
        item={itemSelecionado}
        estado={itemSelecionado ? estadoDoItem(itemSelecionado, adiantaveis) : undefined}
        onClose={() => setItemSelecionadoId(null)}
        onApontar={(valores) =>
          itemSelecionado ? apontamento.mutateAsync({ itemId: itemSelecionado.id, valores }) : undefined
        }
        onAlternarCriterios={(atendidos) =>
          itemSelecionado ? criterios.mutateAsync({ itemId: itemSelecionado.id, atendidos }) : undefined
        }
        onReportarAtraso={(item) => setItemEmAtrasoId(item.id)}
      />

      {itemEmAtraso && (
        <SugestaoAtrasoModal
          isOpen
          onClose={() => setItemEmAtrasoId(null)}
          etapa={{ id: itemEmAtraso.id, nome: itemEmAtraso.titulo, codigoEap: itemEmAtraso.chave }}
          obraId={projetoId}
          analisar={analisar}
          textos={TEXTOS_MODAL}
          onSuccess={(resultado) => setAdiantaveis(new Set(resultado.sugestoes.map((sugestao) => sugestao.etapaId)))}
          onEscolherEtapa={escolherSugestao}
        />
      )}
    </BlueprintLayout>
  );
};

export default DevFlowTrilhaPage;
