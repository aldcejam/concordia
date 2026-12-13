import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import {
  itemBloqueadoFixture,
  itemConcluidoFixture,
  itemEmExecucaoFixture,
  itemPlanejadoFixture,
} from '@/system-design/devflowFixtures';
import { BacklogItemNode } from './BacklogItemNode';

const meta = {
  title: 'System Design/Molecules/BacklogItemNode',
  component: BacklogItemNode,
  tags: ['autodocs'],
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Nó tátil de um item de backlog na trilha do sprint, com chave, título, story points e horas.',
      },
    },
  },
  args: { item: itemEmExecucaoFixture, estado: 'in_progress', onSelect: fn() },
  decorators: [(Story) => <div className="relative h-56 w-64"><Story /></div>],
  render: (args) => <BacklogItemNode {...args} style={{ left: '50%', top: '50%' }} />,
} satisfies Meta<typeof BacklogItemNode>;

export default meta;
type Story = StoryObj<typeof meta>;

export const EmExecucao: Story = {};
export const Concluido: Story = { args: { item: itemConcluidoFixture, estado: 'completed' } };
export const Bloqueado: Story = { args: { item: itemBloqueadoFixture, estado: 'locked' } };
export const Adiantavel: Story = { args: { item: itemPlanejadoFixture, estado: 'accelerate' } };
export const Planejado: Story = { args: { item: itemPlanejadoFixture, estado: 'planned' } };
export const Selecionado: Story = { args: { isSelected: true } };
