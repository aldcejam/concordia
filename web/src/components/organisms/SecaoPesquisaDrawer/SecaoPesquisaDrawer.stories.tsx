import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import {
  secaoBenchmarkFixture,
  secaoBloqueadaFixture,
  secaoComiteFixture,
  secaoConcluidaFixture,
  secaoEmEscritaFixture,
} from '@/system-design/thesisflowFixtures';
import { SecaoPesquisaDrawer } from './SecaoPesquisaDrawer';

const meta = {
  title: 'System Design/Organisms/SecaoPesquisaDrawer',
  component: SecaoPesquisaDrawer,
  tags: ['autodocs'],
  parameters: {
    layout: 'fullscreen',
    docs: {
      description: {
        component:
          'Painel lateral da seção: páginas escritas × validadas sobre a meta, apontamento do autor, validação do orientador e reporte de atraso. Seções empíricas medem unidades e não têm validação.',
      },
    },
  },
  args: {
    isOpen: true,
    secao: secaoEmEscritaFixture,
    estado: 'in_progress',
    onClose: fn(),
    onApontar: fn(),
    onValidar: fn(),
    onReportarAtraso: fn(),
  },
} satisfies Meta<typeof SecaoPesquisaDrawer>;

export default meta;
type Story = StoryObj<typeof meta>;

export const EmEscrita: Story = {};
export const Concluida: Story = { args: { secao: secaoConcluidaFixture, estado: 'completed' } };
export const EmpiricaComComite: Story = { args: { secao: secaoComiteFixture, estado: 'planned' } };
export const EmpiricaNoCluster: Story = { args: { secao: secaoBenchmarkFixture, estado: 'in_progress' } };
export const Bloqueada: Story = { args: { secao: secaoBloqueadaFixture, estado: 'locked' } };
export const ValidacaoRecusada: Story = {
  args: { onValidar: fn(() => Promise.reject(new Error('O orientador não pode validar 13 páginas em SEC-1.2: só 12 foram escritas.'))) },
};
