import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { epicosFixture, itensFixture } from '@/system-design/devflowFixtures';
import { SprintTrail } from './SprintTrail';

const meta = {
  title: 'System Design/Organisms/SprintTrail',
  component: SprintTrail,
  tags: ['autodocs'],
  parameters: {
    layout: 'fullscreen',
    docs: { description: { component: 'Trilha gamificada do sprint com uma seção por épico e um nó tátil por item do backlog.' } },
  },
  args: { epicos: epicosFixture, itens: itensFixture, onSelectItem: fn(), onRetry: fn() },
} satisfies Meta<typeof SprintTrail>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {};
export const ComAdiantavel: Story = { args: { adiantaveisIds: new Set(['it-4']) } };
export const ItemSelecionado: Story = { args: { selectedItemId: 'it-2' } };
export const TudoConcluido: Story = {
  args: {
    itens: itensFixture.map((item) => ({ ...item, percentualAtual: 100, horasConsumidas: item.horasEstimadas, bloqueada: false })),
  },
};
export const Carregando: Story = { args: { isLoading: true } };
export const Erro: Story = { args: { errorMessage: 'Não foi possível conectar à API. Verifique se o backend está em execução.' } };
export const Vazio: Story = { args: { epicos: [], itens: [] } };
