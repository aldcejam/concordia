import type { Meta, StoryObj } from '@storybook/react-vite';
import { fn } from 'storybook/test';
import { itensFixture } from '@/system-design/devflowFixtures';
import { BacklogDependencyForm } from './BacklogDependencyForm';

const meta = {
  title: 'System Design/Organisms/BacklogDependencyForm',
  component: BacklogDependencyForm,
  tags: ['autodocs'],
  parameters: {
    layout: 'padded',
    docs: { description: { component: 'Formulário de vínculo entre itens do backlog (FI, II ou FF) com erro da API.' } },
  },
  decorators: [(Story) => <div className="mx-auto max-w-3xl"><Story /></div>],
  args: { itens: itensFixture, onSubmit: fn(), onDismissError: fn() },
} satisfies Meta<typeof BacklogDependencyForm>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {};
export const Enviando: Story = { args: { isSubmitting: true } };
export const ComErro: Story = { args: { errorMessage: 'Vínculo recusado: criaria um ciclo no backlog (PA-103 → PA-102 → PA-103).' } };
