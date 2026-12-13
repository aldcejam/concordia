
export const APLICACOES = ['concordia', 'devflow', 'thesisflow'] as const;

export type AplicacaoChronos = (typeof APLICACOES)[number];

export interface IdentidadeAplicacao {
  nome: string;
  titulo: string;
  favicon: string;
  apiLocal: string;
  portaDev: number;
}

export const IDENTIDADES: Record<AplicacaoChronos, IdentidadeAplicacao> = {
  concordia: {
    nome: 'Concordia',
    titulo: 'Cronograma de Obras — Concordia',
    favicon: '/icones/concordia.svg',
    apiLocal: 'http://localhost:8080',
    portaDev: 5173,
  },
  devflow: {
    nome: 'DevFlow',
    titulo: 'DevFlow — Backlog e sprints',
    favicon: '/icones/devflow.svg',
    apiLocal: 'http://localhost:8081',
    portaDev: 5175,
  },
  thesisflow: {
    nome: 'ThesisFlow',
    titulo: 'ThesisFlow — TCC e pesquisa',
    favicon: '/icones/thesisflow.svg',
    apiLocal: 'http://localhost:8082',
    portaDev: 5176,
  },
};

export function resolverAplicacao(valor: string | undefined): AplicacaoChronos {
  const nome = (valor ?? '').trim().toLowerCase();
  if (nome === '') return 'concordia';
  if ((APLICACOES as readonly string[]).includes(nome)) return nome as AplicacaoChronos;
  throw new Error(`VITE_CHRONOS_APLICACAO inválida: "${valor}". Use uma destas: ${APLICACOES.join(', ')}.`);
}
