import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import {
  secaoAbntFixture,
  secaoBloqueadaFixture,
  secaoComiteFixture,
  secaoConcluidaFixture,
  secaoEmEscritaFixture,
} from '@/system-design/thesisflowFixtures';
import { SecaoPesquisaNode } from './SecaoPesquisaNode';

const meta = {
  title: 'System Design/Molecules/SecaoPesquisaNode',
  component: SecaoPesquisaNode,
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component: 'Nó de uma seção na trilha do ThesisFlow. Seções textuais mostram páginas validadas sobre a meta; empíricas, unidades concluídas.',
      },
    },
  },
  decorators: [(Story) => <div className="relative h-72"><Story /></div>],
  args: { secao: secaoEmEscritaFixture, estado: 'in_progress', onSelect: fn(), style: { left: '50%', top: '50%' } },
} satisfies Meta<typeof SecaoPesquisaNode>;

export default meta;
type Story = StoryObj<typeof meta>;

export const EmEscrita: Story = {};
export const Concluida: Story = { args: { secao: secaoConcluidaFixture, estado: 'completed' } };
export const ComiteDeEtica: Story = { args: { secao: secaoComiteFixture, estado: 'planned' } };
export const Bloqueada: Story = { args: { secao: secaoBloqueadaFixture, estado: 'locked' } };
export const Adiantavel: Story = { args: { secao: secaoAbntFixture, estado: 'accelerate' } };
