import React from 'react';
import { useNavigate } from 'react-router-dom';
import { FileUp, Plus, RefreshCw } from 'lucide-react';
import { IconeAplicacao } from '@/aplicacoes/aplicacaoAtual';
import { useListarProjetos } from '@/api/devflow/devflow';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton';
import { ProjetoSoftwareCard } from '@/components/molecules/ProjetoSoftwareCard/ProjetoSoftwareCard';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { problemMessage } from '@/services/apiProblem';
import type { ProjetoSoftware } from '@/types/devflow';
import { corpoOk, erroDaConsulta } from '@/utils/devflow';

const SEM_PROJETOS: ProjetoSoftware[] = [];

export const DevFlowProjetosPage: React.FC = () => {
  const navigate = useNavigate();
  const consulta = useListarProjetos();
  const erro = erroDaConsulta(consulta);
  const projetos = corpoOk<ProjetoSoftware[]>(consulta.data) ?? SEM_PROJETOS;

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="DevFlow · Backlog e sprints"
          title="Projetos de software"
          subtitle="Acompanhe o backlog como uma trilha: cada item concluído libera o próximo passo do sprint."
          actions={
            <TactileButton variant="action" onClick={() => navigate('/novo')} leftIcon={<Plus className="size-4" />}>
              Novo projeto
            </TactileButton>
          }
        />
      }
    >
      <div className="mx-auto max-w-6xl space-y-6 p-4 lg:p-8">
        {consulta.isLoading && (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Carregando projetos">
            {[0, 1, 2].map((indice) => (
              <div key={indice} className="h-48 animate-pulse rounded-2xl border border-border bg-card/70" />
            ))}
          </div>
        )}

        {!consulta.isLoading && erro !== undefined && (
          <InlineAlert variant="error" title="Não foi possível carregar os projetos">
            <p>{problemMessage(erro)}</p>
            <TactileButton variant="outline" size="sm" className="mt-3" onClick={() => void consulta.refetch()} leftIcon={<RefreshCw className="size-3.5" />}>
              Tentar novamente
            </TactileButton>
          </InlineAlert>
        )}

        {!consulta.isLoading && erro === undefined && projetos.length === 0 && (
          <div role="status" className="rounded-2xl border border-dashed border-border bg-card/80 p-10 text-center">
            <IconeAplicacao className="mx-auto size-10 text-muted-foreground" aria-hidden />
            <h2 className="mt-3 text-lg font-extrabold text-foreground">Nenhum projeto de software ainda</h2>
            <p className="mt-1 text-sm text-muted-foreground">Importe um backlog em JSON ou crie um projeto vazio para começar.</p>
            <TactileButton className="mt-5" variant="action" onClick={() => navigate('/novo')} leftIcon={<FileUp className="size-4" />}>
              Criar primeiro projeto
            </TactileButton>
          </div>
        )}

        {erro === undefined && projetos.length > 0 && (
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Projetos de software">
            {projetos.map((projeto) => (
              <li key={projeto.id} className="flex">
                <ProjetoSoftwareCard projeto={projeto} onOpen={(alvo) => navigate(`/projetos/${alvo.id}`)} />
              </li>
            ))}
          </ul>
        )}
      </div>
    </BlueprintLayout>
  );
};

export default DevFlowProjetosPage;
