import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import {
  itemBloqueadoFixture,
  itemConcluidoFixture,
  itemEmExecucaoFixture,
  itemPlanejadoFixture,
  itemSemAceiteFixture,
} from '@/system-design/devflowFixtures';
import { BacklogItemDrawer } from './BacklogItemDrawer';

const meta = {
  title: 'System Design/Organisms/BacklogItemDrawer',
  component: BacklogItemDrawer,
  tags: ['autodocs'],
  parameters: {
    layout: 'fullscreen',
    docs: {
      description: {
        component:
          'Painel lateral do item de backlog: dados, apontamento de horas (total acumulado), critérios de aceite e reporte de atraso.',
      },
    },
  },
  args: {
    isOpen: true,
    item: itemEmExecucaoFixture,
    estado: 'in_progress',
    onClose: fn(),
    onApontar: fn(),
    onAlternarCriterios: fn(),
    onReportarAtraso: fn(),
  },
} satisfies Meta<typeof BacklogItemDrawer>;

export default meta;
type Story = StoryObj<typeof meta>;

export const EmExecucao: Story = {};
export const Planejado: Story = { args: { item: itemPlanejadoFixture, estado: 'planned' } };
export const Bloqueado: Story = { args: { item: itemBloqueadoFixture, estado: 'locked' } };
export const Concluido: Story = { args: { item: itemConcluidoFixture, estado: 'completed' } };
export const TravadoSemAceite: Story = { args: { item: itemSemAceiteFixture, estado: 'in_progress' } };
export const ApontamentoComErro: Story = {
  args: { onApontar: fn(() => Promise.reject(new Error('Horas consumidas não podem ser menores que o apontamento anterior.'))) },
};
