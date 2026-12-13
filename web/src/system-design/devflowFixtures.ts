import type {
  AnaliseAtrasoSprint,
  BacklogImportacao,
  BacklogItem,
  DependenciaBacklog,
  Epico,
  ProjetoSoftware,
} from '@/types/devflow';

export const projetoFixture: ProjetoSoftware = {
  id: 'proj-1',
  descricao: 'Portal de Autoatendimento — Sprint 12',
  status: 'EM_ANDAMENTO',
  velocityPontos: 34,
  repositorio: 'github.com/acme/portal-autoatendimento',
  totalStoryPoints: 29,
  progresso: 38.5,
};

export const projetoVazioFixture: ProjetoSoftware = {
  id: 'proj-2',
  descricao: 'Aplicativo Mobile — Planejamento',
  status: 'EM_PLANEJAMENTO',
  velocityPontos: 21,
  repositorio: null,
  totalStoryPoints: 0,
  progresso: 0,
};

export const epicosFixture: Epico[] = [
  { id: 'ep-auth', chave: 'EP-1', nome: 'Autenticação e acesso', objetivo: 'Login seguro e recuperação de senha', progressoConsolidado: 62.5 },
  { id: 'ep-pag', chave: 'EP-2', nome: 'Pagamentos', objetivo: 'Cobrança recorrente e conciliação', progressoConsolidado: 10 },
];

const item = (parcial: Partial<BacklogItem> & Pick<BacklogItem, 'id' | 'chave' | 'titulo'>): BacklogItem => ({
  tipo: 'HISTORIA',
  idEpico: 'ep-auth',
  storyPoints: 5,
  valorNegocio: 8,
  squad: 'Squad Alfa',
  branch: null,
  horasEstimadas: 16,
  horasConsumidas: 0,
  criteriosAtendidos: false,
  percentualAtual: 0,
  peso: 0.2,
  bloqueada: false,
  bloqueadaPor: [],
  ...parcial,
});

export const itemConcluidoFixture = item({
  id: 'it-1',
  chave: 'PA-101',
  titulo: 'Tela de login com e-mail e senha',
  horasConsumidas: 14,
  criteriosAtendidos: true,
  percentualAtual: 100,
  branch: 'feature/PA-101-login',
});

export const itemEmExecucaoFixture = item({
  id: 'it-2',
  chave: 'PA-102',
  titulo: 'Recuperação de senha por e-mail',
  storyPoints: 3,
  horasEstimadas: 12,
  horasConsumidas: 6,
  percentualAtual: 50,
  branch: 'feature/PA-102-recuperar-senha',
});

export const itemBloqueadoFixture = item({
  id: 'it-3',
  chave: 'PA-103',
  titulo: 'Autenticação em dois fatores',
  storyPoints: 8,
  horasEstimadas: 24,
  bloqueada: true,
  bloqueadaPor: ['PA-102'],
});

export const itemPlanejadoFixture = item({
  id: 'it-4',
  chave: 'PA-201',
  titulo: 'Cobrança recorrente via cartão',
  idEpico: 'ep-pag',
  tipo: 'TAREFA',
  storyPoints: 8,
  horasEstimadas: 30,
  squad: 'Squad Beta',
});

export const itemSemEpicoFixture = item({
  id: 'it-5',
  chave: 'PA-301',
  titulo: 'Ajustar contraste do tema escuro',
  idEpico: null,
  tipo: 'TAREFA',
  storyPoints: 2,
  horasEstimadas: 6,
});

export const itemSemAceiteFixture = item({
  id: 'it-6',
  chave: 'PA-202',
  titulo: 'Conciliação bancária diária',
  idEpico: 'ep-pag',
  horasEstimadas: 10,
  horasConsumidas: 12,
  percentualAtual: 99,
});

export const itensFixture: BacklogItem[] = [
  itemConcluidoFixture,
  itemEmExecucaoFixture,
  itemBloqueadoFixture,
  itemPlanejadoFixture,
  itemSemAceiteFixture,
  itemSemEpicoFixture,
];

export const dependenciasFixture: DependenciaBacklog[] = [
  {
    id: 'dep-1',
    idPredecessora: 'it-2',
    predecessora: 'PA-102',
    idSucessora: 'it-3',
    sucessora: 'PA-103',
    tipo: 'FI',
    obrigatoria: true,
  },
];

export const analiseAtrasoFixture: AnaliseAtrasoSprint = {
  itemAtrasadoId: 'it-2',
  itemAtrasadoChave: 'PA-102',
  itemAtrasadoTitulo: 'Recuperação de senha por e-mail',
  motivo: 'Provedor de e-mail instável',
  diasAtraso: 2,
  parecer: 'Há um item independente que pode ser antecipado sem violar dependências.',
  sugestoes: [
    {
      itemId: 'it-4',
      chave: 'PA-201',
      titulo: 'Cobrança recorrente via cartão',
      justificativa: 'Sem predecessoras pendentes e com squad diferente do item atrasado.',
    },
  ],
};

export const backlogJsonFixture: BacklogImportacao = {
  nome: 'Portal de Autoatendimento — Sprint 12',
  velocityPontos: 34,
  repositorio: 'github.com/acme/portal-autoatendimento',
  epicos: [
    {
      chave: 'EP-1',
      nome: 'Autenticação e acesso',
      objetivo: 'Login seguro',
      itens: [
        { chave: 'PA-101', titulo: 'Tela de login', storyPoints: 5, horasEstimadas: 16, criteriosAceite: ['Login válido redireciona'] },
        { chave: 'PA-102', titulo: 'Recuperar senha', storyPoints: 3, horasEstimadas: 12, dependeDe: ['PA-101'] },
      ],
    },
    {
      chave: 'EP-2',
      nome: 'Pagamentos',
      itens: [{ chave: 'PA-201', titulo: 'Cobrança recorrente', tipo: 'TAREFA', storyPoints: 8, horasEstimadas: 30 }],
    },
  ],
};

export const backlogJsonTextoFixture = JSON.stringify(backlogJsonFixture, null, 2);
