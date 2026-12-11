/**
 * Tela de dependências (UC-OBR-006) com os organismos reais, na mesma composição da DependenciasPage.
 * Filtro do navegador e busca do seletor de predecessora são estado interno dos componentes: o Puppet os
 * opera com eventos de DOM, e a chave da grade remonta tudo a cada fase para o roteiro ser reversível.
 */
import { memo, useMemo } from 'react';
import { Map } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { TactileButton } from '@/components/atoms/TactileButton/TactileButton';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { DependencyEditor } from '@/components/organisms/DependencyEditor/DependencyEditor';
import { DependencyTable } from '@/components/organisms/DependencyTable/DependencyTable';
import { EtapaNavigator } from '@/components/organisms/EtapaNavigator/EtapaNavigator';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import type { DependenciaListada, EtapaDependencias } from '@/types/dependencias';
import { OBRA_NOME } from '../../data/demoObra';
import { Puppet } from '../puppet';
import type { PuppetAction } from '../puppetActions';

const noop = () => undefined;

export interface DepsScreenProps {
  etapas: EtapaDependencias[];
  dependencias: DependenciaListada[];
  selectedId: string | null;
  adding: boolean;
  sucesso: string | null;
  /** Muda a cada fase do roteiro; remonta navegador e editor para o Puppet refazer a sequência. */
  phaseKey: string;
  actions: PuppetAction[];
}

export const DepsScreen = memo(function DepsScreen({ etapas, dependencias, selectedId, adding, sucesso, phaseKey, actions }: DepsScreenProps) {
  const selecionada = useMemo(() => {
    const porId = etapas.find((etapa) => etapa.id === selectedId);
    if (porId) return porId;
    return etapas.find((etapa) => (etapa.predecessoras?.length ?? 0) + (etapa.sucessoras?.length ?? 0) > 0) ?? etapas[0];
  }, [etapas, selectedId]);
  const bloqueadas = etapas.filter((etapa) => etapa.bloqueada).length;

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="UC06 · Dependências construtivas"
          title={OBRA_NOME}
          subtitle="Defina quais etapas precisam terminar (FI), iniciar (II) ou terminar juntas (FF) antes de outras. Ciclos são bloqueados automaticamente."
          onBack={noop}
          backLabel="Voltar para a trilha"
          stats={[
            { label: 'Etapas', value: etapas.length },
            { label: 'Vínculos', value: dependencias.length },
            { label: 'Bloqueadas', value: bloqueadas, tone: 'warning' },
            { label: 'Liberadas', value: etapas.length - bloqueadas, tone: 'gold' },
          ]}
          actions={
            <TactileButton variant="action" data-demo="ver-trilha" leftIcon={<Map className="size-4" />}>
              Ver trilha
            </TactileButton>
          }
        />
      }
    >
      <div className="mx-auto max-w-6xl space-y-6 p-4 lg:p-8">
        {sucesso && (
          <InlineAlert variant="success" data-demo="sucesso-vinculo" onDismiss={noop}>
            {sucesso}
          </InlineAlert>
        )}
        <div key={phaseKey} className="grid grid-cols-[minmax(0,1fr)] items-start gap-6 lg:grid-cols-[340px_minmax(0,1fr)]">
          <EtapaNavigator etapas={etapas} selectedId={selecionada?.id ?? null} onSelect={noop} className="lg:sticky lg:top-6" />
          {selecionada && (
            <div data-demo="editor" className="min-w-0">
              <DependencyEditor etapa={selecionada} etapas={etapas} onAdd={noop} onRemove={noop} adding={adding} />
            </div>
          )}
          <Puppet actions={actions} />
        </div>

        <section data-demo="matriz" aria-labelledby="matriz-title" className="space-y-3">
          <h2 id="matriz-title" className="text-sm font-extrabold uppercase tracking-widest text-muted-foreground">
            Matriz de dependências ({dependencias.length})
          </h2>
          <DependencyTable dependencias={dependencias} onRemove={noop} onSelectEtapa={noop} />
        </section>
      </div>
    </BlueprintLayout>
  );
});
