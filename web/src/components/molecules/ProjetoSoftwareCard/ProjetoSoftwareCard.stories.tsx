import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { projetoFixture, projetoVazioFixture } from '@/system-design/devflowFixtures';
import { ProjetoSoftwareCard } from './ProjetoSoftwareCard';

const meta = {
  title: 'System Design/Molecules/ProjetoSoftwareCard',
  component: ProjetoSoftwareCard,
  tags: ['autodocs'],
  parameters: {
    layout: 'centered',
    docs: { description: { component: 'Resumo de um projeto de software: repositório, status, velocity, backlog e progresso.' } },
  },
  decorators: [(Story) => <div className="w-[380px]"><Story /></div>],
  args: { projeto: projetoFixture, onOpen: fn() },
} satisfies Meta<typeof ProjetoSoftwareCard>;

export default meta;
type Story = StoryObj<typeof meta>;

export const EmAndamento: Story = {};
export const EmPlanejamentoSemRepositorio: Story = { args: { projeto: projetoVazioFixture } };
export const Concluido: Story = { args: { projeto: { ...projetoFixture, status: 'CONCLUIDA', progresso: 100 } } };
