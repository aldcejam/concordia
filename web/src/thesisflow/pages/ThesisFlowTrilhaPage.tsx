import React, { useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Network } from 'lucide-react';
import {
  analisarAtrasoPesquisa,
  aplicarAdiantamentoPesquisa,
  apontarAvancoCapitulo,
  getBuscarProjetoPesquisaPorIdQueryKey,
  getListarBlocosPesquisaQueryKey,
  getListarCapitulosPesquisaQueryKey,
  getListarProjetosPesquisaQueryKey,
  useBuscarProjetoPesquisaPorId,
  useListarBlocosPesquisa,
  useListarCapitulosPesquisa,
  validarPaginasOrientador,
} from '@/api/thesisflow/thesisflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { SugestaoAtrasoModal } from '@/components/molecules/SugestaoAtrasoModal';
import type { AnaliseAtrasoResult, SugestaoItem } from '@/components/molecules/SugestaoAtrasoModal';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { ResearchTrail } from '@/components/organisms/ResearchTrail/ResearchTrail';
import { SecaoPesquisaDrawer } from '@/components/organisms/SecaoPesquisaDrawer/SecaoPesquisaDrawer';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { ensureOk, problemMessage } from '@/services/apiProblem';
import type {
  AnaliseAtrasoPesquisa,
  ApontamentoPesquisaValores,
  BlocoPesquisa,
  ProjetoPesquisa,
  SecaoPesquisa,
  ValidacaoOrientadorValores,
} from '@/types/thesisflow';
import { corpoOk, erroDaConsulta, estadoDaSecao, formatPercentual } from '@/utils/thesisflow';

const SEM_BLOCOS: BlocoPesquisa[] = [];
const SEM_SECOES: SecaoPesquisa[] = [];

function paraAnaliseDoModal(analise: AnaliseAtrasoPesquisa): AnaliseAtrasoResult {
  return {
    etapaAtrasadaId: analise.capituloAtrasadoId,
    etapaAtrasadaCodigo: analise.capituloAtrasadoCodigo,
    etapaAtrasadaNome: analise.capituloAtrasadoTitulo,
    motivo: analise.motivo,
    diasAtraso: analise.diasAtraso,
    mensagem: analise.parecer ?? undefined,
    sugestoes: analise.sugestoes.map((sugestao) => ({
      etapaId: sugestao.capituloId,
      codigoEap: sugestao.codigo,
      nome: sugestao.titulo,
      justificativa: sugestao.justificativa,
    })),
  };
}

const TEXTOS_MODAL = {
  titulo: 'Reprogramação do trabalho',
  entidade: 'Seção',
  secaoOpcoes: 'Frentes teóricas para adiantar',
  acaoAdiantar: 'Adiantar esta seção',
  motivoInicial: '',
};

export const ThesisFlowTrilhaPage: React.FC = () => {
  const { projetoId = '' } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [secaoSelecionadaId, setSecaoSelecionadaId] = useState<string | null>(null);
  const [secaoEmAtrasoId, setSecaoEmAtrasoId] = useState<string | null>(null);
  const [adiantaveis, setAdiantaveis] = useState<ReadonlySet<string>>(new Set());
  const [mensagem, setMensagem] = useState<string | null>(null);
  const [erroAdiantamento, setErroAdiantamento] = useState<string | null>(null);

  const habilitada = { query: { enabled: Boolean(projetoId) } };
  const projetoQuery = useBuscarProjetoPesquisaPorId(projetoId, habilitada);
  const blocosQuery = useListarBlocosPesquisa(projetoId, habilitada);
  const secoesQuery = useListarCapitulosPesquisa(projetoId, habilitada);

  const projeto = corpoOk<ProjetoPesquisa>(projetoQuery.data);
  const blocos = corpoOk<BlocoPesquisa[]>(blocosQuery.data) ?? SEM_BLOCOS;
  const secoes = corpoOk<SecaoPesquisa[]>(secoesQuery.data) ?? SEM_SECOES;

  const carregando = projetoQuery.isLoading || blocosQuery.isLoading || secoesQuery.isLoading;
  const erro = erroDaConsulta(projetoQuery) ?? erroDaConsulta(blocosQuery) ?? erroDaConsulta(secoesQuery);
  const projetoNaoEncontrado = (projetoQuery.data as { status: number } | undefined)?.status === 404;

  const secaoSelecionada = secoes.find((secao) => secao.id === secaoSelecionadaId) ?? null;
  const secaoEmAtraso = secoes.find((secao) => secao.id === secaoEmAtrasoId) ?? null;

  const bloqueadas = useMemo(() => secoes.filter((secao) => secao.bloqueada && secao.percentualAtual < 100).length, [secoes]);

  const atualizar = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: getBuscarProjetoPesquisaPorIdQueryKey(projetoId) }),
      queryClient.invalidateQueries({ queryKey: getListarBlocosPesquisaQueryKey(projetoId) }),
      queryClient.invalidateQueries({ queryKey: getListarCapitulosPesquisaQueryKey(projetoId) }),
      queryClient.invalidateQueries({ queryKey: getListarProjetosPesquisaQueryKey() }),
    ]);

  const apontamento = useMutation({
    mutationFn: async ({ secaoId, valores }: { secaoId: string; valores: ApontamentoPesquisaValores }) =>
      ensureOk(await apontarAvancoCapitulo(projetoId, secaoId, valores)).data,
    onSuccess: atualizar,
  });

  const validacao = useMutation({
    mutationFn: async ({ secaoId, valores }: { secaoId: string; valores: ValidacaoOrientadorValores }) =>
      ensureOk(await validarPaginasOrientador(projetoId, secaoId, valores)).data,
    onSuccess: atualizar,
  });

  const adiantamento = useMutation({
    mutationFn: async ({ atrasadoId, adiantadoId }: { atrasadoId: string; adiantadoId: string }) =>
      ensureOk(await aplicarAdiantamentoPesquisa(projetoId, { capituloAtrasadoId: atrasadoId, capituloAdiantadoId: adiantadoId })).data,
    onSuccess: async (_, { adiantadoId }) => {
      setAdiantaveis(new Set([adiantadoId]));
      await atualizar();
    },
    onError: (error) => setErroAdiantamento(problemMessage(error)),
  });

  const analisar = async ({ id, motivo, diasAtraso }: { id: string; motivo: string; diasAtraso: number }) => {
    const analise = ensureOk(await analisarAtrasoPesquisa(projetoId, { capituloId: id, motivo, diasAtraso })).data as AnaliseAtrasoPesquisa;
    return paraAnaliseDoModal(analise);
  };

  const escolherSugestao = (sugestao: SugestaoItem, resultado: AnaliseAtrasoResult) => {
    setErroAdiantamento(null);
    setMensagem(null);
    adiantamento.mutate(
      { atrasadoId: resultado.etapaAtrasadaId, adiantadoId: sugestao.etapaId },
      {
        onSuccess: () =>
          setMensagem(`${sugestao.codigoEap} foi adiantada para logo após ${resultado.etapaAtrasadaCodigo}. A seção aparece em dourado na trilha.`),
      },
    );
  };

  const mensagemErro = erro !== undefined ? (projetoNaoEncontrado ? 'O trabalho informado não existe ou foi removido.' : problemMessage(erro)) : null;
  const refazer = () => void Promise.all([projetoQuery.refetch(), blocosQuery.refetch(), secoesQuery.refetch()]);

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow={projeto ? `ThesisFlow · Orientação de ${projeto.orientador}` : 'ThesisFlow · Trilha do trabalho'}
          title={projeto?.titulo ?? 'Trilha do trabalho'}
          subtitle="Clique em uma seção para apontar páginas escritas, registrar a validação do orientador ou reportar atraso."
          onBack={() => navigate('/')}
          backLabel="Voltar aos trabalhos"
          stats={
            projeto && !erro
              ? [
                  { label: 'Progresso', value: formatPercentual(projeto.progresso) },
                  { label: 'Páginas validadas', value: `${projeto.totalPaginasValidadas}/${projeto.totalMetaPaginas}` },
                  { label: 'Seções', value: projeto.totalSecoes },
                  { label: 'Bloqueadas', value: bloqueadas, tone: 'warning' },
                ]
              : undefined
          }
          actions={
            <TactileButton variant="action" onClick={() => navigate(`/projetos/${projetoId}/dependencias`)} leftIcon={<Network className="size-4" />}>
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

      <ResearchTrail
        blocos={blocos}
        secoes={secoes}
        adiantaveisIds={adiantaveis}
        selectedSecaoId={secaoSelecionadaId}
        onSelectSecao={(secao) => setSecaoSelecionadaId(secao.id)}
        isLoading={carregando}
        errorMessage={mensagemErro}
        onRetry={refazer}
      />

      <SecaoPesquisaDrawer
        isOpen={secaoSelecionada !== null && secaoEmAtrasoId === null}
        secao={secaoSelecionada}
        estado={secaoSelecionada ? estadoDaSecao(secaoSelecionada, adiantaveis) : undefined}
        onClose={() => setSecaoSelecionadaId(null)}
        onApontar={(valores) => (secaoSelecionada ? apontamento.mutateAsync({ secaoId: secaoSelecionada.id, valores }) : undefined)}
        onValidar={(valores) => (secaoSelecionada ? validacao.mutateAsync({ secaoId: secaoSelecionada.id, valores }) : undefined)}
        onReportarAtraso={(secao) => setSecaoEmAtrasoId(secao.id)}
      />

      {secaoEmAtraso && (
        <SugestaoAtrasoModal
          isOpen
          onClose={() => setSecaoEmAtrasoId(null)}
          etapa={{ id: secaoEmAtraso.id, nome: secaoEmAtraso.titulo, codigoEap: secaoEmAtraso.codigo }}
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

export default ThesisFlowTrilhaPage;
