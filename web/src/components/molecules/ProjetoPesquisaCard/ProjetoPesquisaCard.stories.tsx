import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { projetoPesquisaFixture, projetoPesquisaVazioFixture } from '@/system-design/thesisflowFixtures';
import { ProjetoPesquisaCard } from './ProjetoPesquisaCard';

const meta = {
  title: 'System Design/Molecules/ProjetoPesquisaCard',
  component: ProjetoPesquisaCard,
  tags: ['autodocs'],
  parameters: {
    docs: { description: { component: 'Card de um trabalho acadêmico no ThesisFlow: autor, orientador, páginas validadas sobre a meta e progresso.' } },
  },
  decorators: [(Story) => <div className="max-w-sm"><Story /></div>],
  args: { projeto: projetoPesquisaFixture, onOpen: fn() },
} satisfies Meta<typeof ProjetoPesquisaCard>;

export default meta;
type Story = StoryObj<typeof meta>;

export const EmAndamento: Story = {};
export const EmPlanejamento: Story = { args: { projeto: projetoPesquisaVazioFixture } };
