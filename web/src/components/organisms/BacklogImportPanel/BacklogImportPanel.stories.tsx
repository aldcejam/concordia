import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { backlogJsonTextoFixture } from '@/system-design/devflowFixtures';
import { BacklogImportPanel } from './BacklogImportPanel';

const meta = {
  title: 'System Design/Organisms/BacklogImportPanel',
  component: BacklogImportPanel,
  tags: ['autodocs'],
  parameters: {
    layout: 'padded',
    docs: {
      description: {
        component: 'Importação do backlog em JSON com validação local, pré-visualização e erros da API.',
      },
    },
  },
  args: { onImportar: fn() },
  decorators: [(Story) => <div className="mx-auto max-w-3xl"><Story /></div>],
} satisfies Meta<typeof BacklogImportPanel>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Vazio: Story = {};
export const JsonValido: Story = { args: { initialText: backlogJsonTextoFixture } };
export const JsonInvalido: Story = { args: { initialText: '{ "nome": "Sprint", ' } };
export const ItemSemHoras: Story = {
  args: {
    initialText: JSON.stringify({ nome: 'X', velocityPontos: 10, epicos: [{ chave: 'E', nome: 'E', itens: [{ chave: 'A', titulo: 'A', storyPoints: 1 }] }] }),
  },
};
export const ErroDaApi: Story = {
  args: { initialText: backlogJsonTextoFixture, errorMessage: 'Dependência circular entre PA-101 e PA-102.' },
};
export const Importando: Story = { args: { initialText: backlogJsonTextoFixture, isImporting: true } };
