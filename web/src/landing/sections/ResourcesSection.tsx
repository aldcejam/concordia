import React from 'react';
import { Bot, Building2, FileText, Hand, History, ShieldCheck, type LucideIcon } from 'lucide-react';

interface Resource {
  icon: LucideIcon;
  title: string;
  text: string;
  uc?: string;
}

const RESOURCES: Resource[] = [
  {
    icon: History,
    title: 'Histórico de medições',
    text: 'Cada medição guarda percentual e quantidade executados sem apagar as anteriores, e libera as sucessoras que ficarem em dia.',
    uc: 'UC-OBR-003',
  },
  {
    icon: Bot,
    title: 'IA com plano B',
    text: 'Sem chave de IA, ou com o provedor fora do ar, uma análise local escolhe as candidatas pelo valor orçado. A obra não fica sem resposta.',
    uc: 'UC-OBR-004',
  },
  {
    icon: ShieldCheck,
    title: 'Dependências sem ciclo',
    text: 'Vínculos que fechariam um ciclo ou repetiriam outro são recusados na hora, com a explicação do motivo.',
    uc: 'UC-OBR-006',
  },
  {
    icon: FileText,
    title: 'EAP também em CSV',
    text: 'Sem planilha SINAPI? Importe a estrutura da EAP num CSV separado por ponto e vírgula.',
    uc: 'UC-OBR-008',
  },
  {
    icon: Building2,
    title: 'Empresas contratadas',
    text: 'Cadastro das empresas da obra, com validação de CNPJ.',
    uc: 'UC-EMP-001',
  },
  {
    icon: Hand,
    title: 'Feito para o canteiro',
    text: 'Áreas de toque de 48 px, foco visível e leitura por cor e ícone. Funciona no escritório e no celular do mestre de obras.',
  },
];

export const ResourcesSection: React.FC = () => (
  <section id="recursos" className="scroll-mt-16 bg-background blueprint-grid">
    <div className="mx-auto max-w-[1500px] px-4 py-20 sm:px-6 lg:px-8 lg:py-28">
      <h2 className="max-w-[22ch] text-4xl font-extrabold leading-[1.05] tracking-[-0.03em] text-foreground sm:text-5xl">
        O que mais vem junto.
      </h2>
      <ul className="mt-12 grid gap-x-12 sm:grid-cols-2 lg:grid-cols-3">
        {RESOURCES.map(({ icon: Icon, title, text, uc }) => (
          <li key={title} className="border-t-2 border-dashed border-border py-7">
            <div className="flex items-center gap-3">
              <span className="grid size-10 shrink-0 place-items-center rounded-xl border border-primary-deep bg-primary text-primary-foreground shadow-tactile">
                <Icon className="size-5" aria-hidden />
              </span>
              <h3 className="text-lg font-extrabold leading-tight text-foreground">{title}</h3>
            </div>
            <p className="mt-3 max-w-[48ch] text-base leading-relaxed text-foreground/75">{text}</p>
            {uc && <p className="mt-2 font-mono text-[11px] font-semibold text-muted-foreground">{uc}</p>}
          </li>
        ))}
      </ul>
    </div>
  </section>
);
