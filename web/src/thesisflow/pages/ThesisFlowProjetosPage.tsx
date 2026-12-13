import React from 'react';
import { useNavigate } from 'react-router-dom';
import { FileUp, Plus, RefreshCw } from 'lucide-react';
import { IconeAplicacao } from '@/aplicacoes/aplicacaoAtual';
import { useListarProjetosPesquisa } from '@/api/thesisflow/thesisflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { ProjetoPesquisaCard } from '@/components/molecules/ProjetoPesquisaCard/ProjetoPesquisaCard';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { problemMessage } from '@/services/apiProblem';
import type { ProjetoPesquisa } from '@/types/thesisflow';
import { corpoOk, erroDaConsulta } from '@/utils/thesisflow';

const SEM_PROJETOS: ProjetoPesquisa[] = [];

export const ThesisFlowProjetosPage: React.FC = () => {
  const navigate = useNavigate();
  const consulta = useListarProjetosPesquisa();
  const erro = erroDaConsulta(consulta);
  const projetos = corpoOk<ProjetoPesquisa[]>(consulta.data) ?? SEM_PROJETOS;

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="ThesisFlow · TCC e pesquisa"
          title="Trabalhos acadêmicos"
          subtitle="Acompanhe o trabalho como uma trilha até a defesa: o avanço conta as páginas validadas pelo orientador."
          actions={
            <TactileButton variant="action" onClick={() => navigate('/novo')} leftIcon={<Plus className="size-4" />}>
              Novo trabalho
            </TactileButton>
          }
        />
      }
    >
      <div className="mx-auto max-w-6xl space-y-6 p-4 lg:p-8">
        {consulta.isLoading && (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Carregando trabalhos">
            {[0, 1, 2].map((indice) => (
              <div key={indice} className="h-52 animate-pulse rounded-2xl border border-border bg-card/70" />
            ))}
          </div>
        )}

        {!consulta.isLoading && erro !== undefined && (
          <InlineAlert variant="error" title="Não foi possível carregar os trabalhos">
            <p>{problemMessage(erro)}</p>
            <TactileButton variant="outline" size="sm" className="mt-3" onClick={() => void consulta.refetch()} leftIcon={<RefreshCw className="size-3.5" />}>
              Tentar novamente
            </TactileButton>
          </InlineAlert>
        )}

        {!consulta.isLoading && erro === undefined && projetos.length === 0 && (
          <div role="status" className="rounded-2xl border border-dashed border-border bg-card/80 p-10 text-center">
            <IconeAplicacao className="mx-auto size-10 text-muted-foreground" aria-hidden />
            <h2 className="mt-3 text-lg font-extrabold text-foreground">Nenhum trabalho acadêmico ainda</h2>
            <p className="mt-1 text-sm text-muted-foreground">Importe o sumário em Markdown ou a estrutura em JSON para começar.</p>
            <TactileButton className="mt-5" variant="action" onClick={() => navigate('/novo')} leftIcon={<FileUp className="size-4" />}>
              Importar primeiro trabalho
            </TactileButton>
          </div>
        )}

        {erro === undefined && projetos.length > 0 && (
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Trabalhos acadêmicos">
            {projetos.map((projeto) => (
              <li key={projeto.id} className="flex">
                <ProjetoPesquisaCard projeto={projeto} onOpen={(alvo) => navigate(`/projetos/${alvo.id}`)} />
              </li>
            ))}
          </ul>
        )}
      </div>
    </BlueprintLayout>
  );
};

export default ThesisFlowProjetosPage;
