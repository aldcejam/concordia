import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { sumarioMarkdownFixture } from '@/system-design/thesisflowFixtures';
import { TccImportPanel } from './TccImportPanel';

const meta = {
  title: 'System Design/Organisms/TccImportPanel',
  component: TccImportPanel,
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          'Importação da estrutura do trabalho no ThesisFlow: sumário em Markdown com metadados (`### [COD] Título | chave=valor`) ou JSON, com pré-visualização antes do envio.',
      },
    },
  },
  decorators: [(Story) => <div className="max-w-3xl"><Story /></div>],
  args: { onImportar: fn() },
} satisfies Meta<typeof TccImportPanel>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Vazio: Story = {};
export const SumarioValido: Story = { args: { initialText: sumarioMarkdownFixture } };
export const SumarioComErro: Story = { args: { initialText: '## [CAP-1] Introdução\n### [SEC-1.1] Contexto | tipo=TEXTUAL' } };
export const JsonValido: Story = {
  args: {
    initialFormato: 'json',
    initialText: JSON.stringify(
      { titulo: 'TCC', orientador: 'Profa. Ana', blocos: [{ codigo: 'CAP-1', nome: 'Introdução', secoes: [{ codigo: 'SEC-1.1', titulo: 'Contexto', meta: 6 }] }] },
      null,
      2,
    ),
  },
};
export const RecusadoPelaApi: Story = {
  args: { initialText: sumarioMarkdownFixture, errorMessage: 'Markdown, linha 12: SEC-2.2 depende de "SEC-9.9", que não existe na estrutura.' },
};
