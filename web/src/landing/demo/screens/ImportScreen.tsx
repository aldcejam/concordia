/**
 * Tela de importação (UC-OBR-001) montada com os componentes reais do design system, na mesma composição da
 * ImportarObraPage. A única diferença é a origem do estado: aqui ele vem da fase do roteiro, não das mutations.
 */
import { memo } from 'react';
import { ArrowRight, FileUp, GitBranch, Map, RotateCcw, Sparkles } from 'lucide-react';
import { InlineAlert } from '@/components/atoms/InlineAlert/InlineAlert';
import { SelectInput } from '@/components/atoms/SelectInput/SelectInput';
import { TactileButton } from '@/components/atoms/TactileButton/TactileButton';
import { TextInput } from '@/components/atoms/TextInput/TextInput';
import { FileDropzone } from '@/components/molecules/FileDropzone/FileDropzone';
import { FormField } from '@/components/molecules/FormField/FormField';
import { ImportSummaryStats } from '@/components/molecules/ImportSummaryStats/ImportSummaryStats';
import { StepIndicator } from '@/components/molecules/StepIndicator/StepIndicator';
import { AppPageHeader } from '@/components/organisms/AppPageHeader/AppPageHeader';
import { ImportPreviewPanel } from '@/components/organisms/ImportPreviewPanel/ImportPreviewPanel';
import { BlueprintLayout } from '@/components/templates/BlueprintLayout/BlueprintLayout';
import { formatMoney } from '@/utils/format';
import { ARQUIVO_NOME, OBRA_NOME, RESUMO_IMPORTACAO } from '../../data/demoObra';
import { Puppet } from '../puppet';
import { clickOn, dragOver, type PuppetAction } from '../puppetActions';

export type ImportPhase = 'vazio' | 'arrastando' | 'validando' | 'revisao' | 'importando' | 'concluido';

const ACCEPT = ['.xlsx', '.xls', '.csv'];
const STEPS = ['Enviar planilha', 'Revisar EAP', 'Trilha gerada'];
const UF_OPTIONS = [{ value: 'RN', label: 'RN' }];
const FUSOS = [{ value: 'America/Fortaleza', label: 'Fortaleza' }];
const noop = () => undefined;

let arquivoDemo: File | null = null;
/** Arquivo fictício com o tamanho de uma planilha analítica real (~480 KB). */
function arquivo(): File {
  arquivoDemo ??= new File([new Uint8Array(491_520)], ARQUIVO_NOME, {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  });
  return arquivoDemo;
}

const DRAG_ACTIONS = [dragOver('[data-demo="dropzone"] label')];
/** A árvore da EAP guarda a expansão em estado interno: o roteiro abre a macroetapa 4 e depois a 4.1. */
const EXPAND_ACTIONS: PuppetAction[][] = [
  [],
  [clickOn('button[aria-label^="Expandir 4 "]')],
  [clickOn('button[aria-label^="Expandir 4 "]'), clickOn('button[aria-label^="Expandir 4.1 "]')],
];

export interface ImportScreenProps {
  phase: ImportPhase;
  /** Níveis da EAP abertos na pré-visualização: 0 (fechada), 1 (macroetapa 4) ou 2 (4 e 4.1). */
  eapAberta: 0 | 1 | 2;
}

export const ImportScreen = memo(function ImportScreen({ phase, eapAberta }: ImportScreenProps) {
  const resumo = phase === 'revisao' || phase === 'importando' ? RESUMO_IMPORTACAO : null;
  const concluido = phase === 'concluido';
  const step = concluido ? 2 : resumo ? 1 : 0;
  const file = phase === 'vazio' || phase === 'arrastando' ? null : arquivo();

  return (
    <BlueprintLayout
      header={
        <AppPageHeader
          eyebrow="UC01 · Nova obra"
          title="Importar orçamento"
          subtitle="Envie a planilha orçamentária (SINAPI analítica ou sintética) ou a EAP em CSV para gerar a EAP, os pesos e a trilha da obra."
          onBack={noop}
          backLabel="Voltar para a trilha"
        />
      }
    >
      <div className="mx-auto max-w-6xl space-y-6 p-4 lg:p-8">
        <StepIndicator steps={STEPS} current={step} className="rounded-2xl border border-border bg-card p-4 shadow-sm" />

        {step < 2 && (
          <section className="space-y-4 rounded-2xl border border-border bg-card p-5 shadow-sm sm:p-6" aria-labelledby="upload-title">
            <h2 id="upload-title" className="flex items-center gap-2 text-sm font-extrabold uppercase tracking-widest text-muted-foreground">
              <FileUp className="size-4" aria-hidden /> 1. Planilha orçamentária
            </h2>
            {/* A chave remonta o dropzone ao sair do arraste, zerando o realce interno dele. */}
            <div key={phase === 'arrastando' ? 'arrastando' : 'parado'} data-demo="dropzone">
              <FileDropzone
                accept={ACCEPT}
                file={file}
                onFileSelected={noop}
                onClear={noop}
                loading={phase === 'validando'}
                loadingLabel="Validando planilha…"
                disabled={phase === 'importando'}
                compact={Boolean(resumo)}
              />
              {phase === 'arrastando' && <Puppet actions={DRAG_ACTIONS} />}
            </div>
          </section>
        )}

        {resumo && (
          <div data-demo="revisao" className="grid grid-cols-[minmax(0,1fr)] items-start gap-6 lg:grid-cols-[minmax(0,1fr)_360px]">
            <div key={`eap-${eapAberta}`} data-demo="preview" className="min-w-0">
              <ImportPreviewPanel
                resumo={resumo}
                fileName={ARQUIVO_NOME}
                className="min-w-0 rounded-2xl border border-border bg-card p-5 shadow-sm sm:p-6"
              />
              <Puppet actions={EXPAND_ACTIONS[eapAberta]} />
            </div>

            <form
              onSubmit={(event) => event.preventDefault()}
              aria-label="Dados da obra"
              className="space-y-5 self-start rounded-2xl border border-border bg-card p-5 shadow-sm lg:sticky lg:top-6"
            >
              <h2 className="text-sm font-extrabold uppercase tracking-widest text-muted-foreground">2. Dados da obra</h2>
              <FormField label="Descrição da obra" required hint="Sugerida a partir do cabeçalho da planilha.">
                {(props) => <TextInput {...props} value={OBRA_NOME} maxLength={255} disabled={phase === 'importando'} onChange={noop} />}
              </FormField>
              <div className="grid grid-cols-[96px_1fr] gap-3">
                <FormField label="UF" required>
                  {(props) => <SelectInput {...props} options={UF_OPTIONS} value="RN" disabled={phase === 'importando'} onChange={noop} />}
                </FormField>
                <FormField label="Fuso horário" required>
                  {(props) => <SelectInput {...props} options={FUSOS} value="America/Fortaleza" disabled={phase === 'importando'} onChange={noop} />}
                </FormField>
              </div>
              <TactileButton
                type="submit"
                variant="action"
                size="lg"
                className="h-12 w-full"
                data-demo="importar"
                loading={phase === 'importando'}
                leftIcon={<Sparkles className="size-4" />}
              >
                Importar e gerar trilha
              </TactileButton>
              <p className="text-center text-xs text-muted-foreground">
                {resumo.totalItens} itens · {formatMoney(resumo.valorTotalComBdi)}
              </p>
            </form>
          </div>
        )}

        {concluido && (
          <section data-demo="sucesso" aria-labelledby="sucesso-title" className="space-y-6 rounded-2xl border border-emerald-300 bg-card p-5 shadow-sm sm:p-8">
            <InlineAlert variant="success" title={<span id="sucesso-title">Obra importada com sucesso!</span>}>
              “{OBRA_NOME}” foi criada com {RESUMO_IMPORTACAO.totalItens} itens de serviço, {RESUMO_IMPORTACAO.totalMacroetapas} macroetapas e custo
              total de <strong>{formatMoney(RESUMO_IMPORTACAO.valorTotalComBdi)}</strong>. Os pesos somam {RESUMO_IMPORTACAO.somaPesos}%.
            </InlineAlert>
            <ImportSummaryStats resumo={RESUMO_IMPORTACAO} />
            <div className="grid gap-3 sm:grid-cols-3">
              <TactileButton variant="primary" size="lg" className="h-12" leftIcon={<Map className="size-4" />} rightIcon={<ArrowRight className="size-4" />}>
                Abrir trilha da obra
              </TactileButton>
              <TactileButton variant="gold" size="lg" className="h-12" data-demo="abrir-dependencias" leftIcon={<GitBranch className="size-4" />}>
                Configurar dependências
              </TactileButton>
              <TactileButton variant="outline" size="lg" className="h-12" leftIcon={<RotateCcw className="size-4" />}>
                Importar outra planilha
              </TactileButton>
            </div>
          </section>
        )}
      </div>
    </BlueprintLayout>
  );
});
