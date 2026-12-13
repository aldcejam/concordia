import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { blocosPesquisaFixture, secoesPesquisaFixture } from '@/system-design/thesisflowFixtures';
import { ResearchTrail } from './ResearchTrail';

const meta = {
  title: 'System Design/Organisms/ResearchTrail',
  component: ResearchTrail,
  tags: ['autodocs'],
  parameters: {
    layout: 'fullscreen',
    docs: {
      description: {
        component:
          'Trilha do ThesisFlow: um banner por bloco (capítulo) e um nó por seção, até o marco da defesa. Seções sugeridas pela reprogramação ficam douradas.',
      },
    },
  },
  args: { blocos: blocosPesquisaFixture, secoes: secoesPesquisaFixture, onSelectSecao: fn(), onRetry: fn() },
} satisfies Meta<typeof ResearchTrail>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Trabalho: Story = {};
export const ComAdiantavel: Story = { args: { adiantaveisIds: new Set(['sec-3-1']) } };
export const Carregando: Story = { args: { isLoading: true } };
export const ComErro: Story = { args: { errorMessage: 'Não foi possível carregar a trilha do trabalho.' } };
export const SemSecoes: Story = { args: { blocos: [], secoes: [] } };
