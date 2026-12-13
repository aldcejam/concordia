import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import {
  EXEMPLO_BACKLOG_JSON,
  EXEMPLO_EAP_CSV,
  EXEMPLO_ESTRUTURA_JSON,
  EXEMPLO_PLANILHA_SINTETICA,
  EXEMPLO_SUMARIO_MARKDOWN,
} from '@/exemplos/exemplosImportacao';
import { ExemploArquivoModal } from './ExemploArquivoModal';

const meta = {
  title: 'System Design/Organisms/ExemploArquivoModal',
  component: ExemploArquivoModal,
  tags: ['autodocs'],
  parameters: {
    layout: 'fullscreen',
    docs: {
      description: {
        component:
          'Exemplo detalhado de um arquivo de importação: o conteúdo (texto numerado ou planilha), os campos com os obrigatórios marcados, as regras de leitura, o download e o "Usar este exemplo". Com mais de um formato, cada um vira uma aba. Aberto pelo `VerExemploArquivo`.',
      },
    },
  },
  args: { onFechar: fn(), onUsar: fn() },
} satisfies Meta<typeof ExemploArquivoModal>;

export default meta;
type Story = StoryObj<typeof meta>;

export const ConcordiaPlanilha: Story = { args: { exemplos: [EXEMPLO_PLANILHA_SINTETICA, EXEMPLO_EAP_CSV] } };
export const ConcordiaCsv: Story = { args: { exemplos: [EXEMPLO_PLANILHA_SINTETICA, EXEMPLO_EAP_CSV], inicial: EXEMPLO_EAP_CSV.id } };
export const DevFlowBacklog: Story = { args: { exemplos: [EXEMPLO_BACKLOG_JSON] } };
export const ThesisFlowSumario: Story = { args: { exemplos: [EXEMPLO_SUMARIO_MARKDOWN, EXEMPLO_ESTRUTURA_JSON] } };
export const SemUsarExemplo: Story = { args: { exemplos: [EXEMPLO_BACKLOG_JSON], onUsar: undefined } };
