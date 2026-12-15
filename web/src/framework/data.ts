import { GitPullRequestArrow, GraduationCap, HardHat, type LucideIcon } from 'lucide-react';

/**
 * Conteúdo da página do framework. Tudo o que muda entre aplicações mora em `APPS`: para incluir uma nova
 * instância, basta acrescentar uma entrada com o mesmo formato.
 */

export type FrozenId = 'hierarquia' | 'precedencias' | 'medicao' | 'independentes' | 'sugestoes';
export type HotId = 'recurso' | 'progresso' | 'recomendacao' | 'importacao';

export interface FrozenSpot {
  id: FrozenId;
  title: string;
  solves: string;
  /** O que cada aplicação teria de reescrever sem o núcleo. */
  without: string;
  classes: string;
}

export interface HotSpot {
  id: HotId;
  title: string;
  asks: string[];
  classes: string;
}

export const FROZEN: FrozenSpot[] = [
  {
    id: 'hierarquia',
    title: 'Árvore e consolidação',
    solves:
      'Monta a árvore do projeto e sobe o avanço das folhas até a raiz, cada item com o seu peso.',
    without: 'cada aplicação teria a sua árvore e a sua soma de percentuais.',
    classes: 'Agrupamento · Atividade · GerenciadorCronograma',
  },
  {
    id: 'precedencias',
    title: 'Dependências',
    solves: 'Bloqueia o que ainda não pode começar e libera sozinho quando a predecessora avança.',
    without: 'cada aplicação reimplementaria o grafo e as regras FI, II e FF.',
    classes: 'GerenciadorDependencias · RegraLiberacao · GrafoDependencias',
  },
  {
    id: 'medicao',
    title: 'Medição e prazos',
    solves:
      'Toda medição passa pelo mesmo fluxo: validar, calcular, propagar na árvore e conferir o prazo.',
    without:
      'cada aplicação teria o seu fluxo de medição, com a ordem dos passos podendo divergir.',
    classes: 'GerenciadorMedicoes (Template Method)',
  },
  {
    id: 'independentes',
    title: 'Quem pode adiantar',
    solves:
      'Quando algo atrasa, separa as atividades que podem ir à frente sem quebrar nenhuma dependência.',
    without:
      'cada aplicação teria de percorrer o grafo por conta própria para achar as candidatas.',
    classes: 'GerenciadorDependencias.buscarCandidatasIndependentes',
  },
  {
    id: 'sugestoes',
    title: 'Aplicar a sugestão',
    solves:
      'Leva as sugestões até a tela e, quando a pessoa escolhe uma, a reposiciona logo depois da atrasada.',
    without: 'cada aplicação teria a sua forma de reordenar a trilha.',
    classes: 'VerificadorAtrasosERecomendacao',
  },
];

export const HOT: HotSpot[] = [
  {
    id: 'recurso',
    title: 'O item de trabalho',
    asks: [
      'O que é uma atividade neste domínio',
      'Os atributos que ela carrega',
      'A unidade em que é medida',
    ],
    classes: 'Atividade · IFabricaCronograma',
  },
  {
    id: 'progresso',
    title: 'Como medir o avanço',
    asks: [
      'Validar a medição',
      'Transformar a medição em percentual',
      'Dizer quanto a atividade pesa no projeto',
    ],
    classes: 'IRegraCalculoProgresso',
  },
  {
    id: 'recomendacao',
    title: 'O que adiantar primeiro',
    asks: [
      'Escolher entre as candidatas que o núcleo encontrou',
      'Explicar por que cada uma foi sugerida',
      'Dizer se a escolhida pode mesmo ir à frente',
    ],
    classes: 'IRegraRecomendacaoAdiantamento',
  },
  {
    id: 'importacao',
    title: 'De onde vem o cronograma',
    asks: ['Ler a fonte do domínio', 'Seguir os três passos na ordem que o núcleo impõe'],
    classes: 'ImportadorCronograma (Template Method)',
  },
];

export interface SceneNode {
  code: string;
  name: string;
}

export interface TreeLeaf extends SceneNode {
  weight: number;
  target: number;
}

export interface AppInstance {
  id: string;
  name: string;
  domain: string;
  icon: LucideIcon;
  /** Classe CSS que define --app, --app-deep e --app-soft (framework.css). */
  tone: string;
  words: {
    atividade: string;
    atividades: string;
    /** Como o peso aparece na árvore. */
    weightLabel: (weight: number) => string;
    /** Base do peso definida pelo hot spot de avanço. */
    weightBasis: string;
  };
  tree: { root: string; groups: { name: string; leaves: TreeLeaf[] }[] };
  /** Predecessora, sucessora por FI e sucessora por II. */
  precedence: { a: SceneNode; fi: SceneNode; ii: SceneNode };
  measure: {
    item: SceneNode;
    deadlineDay: number;
    entries: { day: number; input: string; percent: number }[];
  };
  independence: {
    delayed: SceneNode;
    descendant: SceneNode;
    started: SceneNode;
    blocked: SceneNode & { by: string };
    free: SceneNode[];
  };
  apply: {
    /** Trilha antes de aplicar; a atrasada e a escolhida estão nela. */
    trail: SceneNode[];
    delayed: string;
    chosen: string;
    suggestions: { code: string; reason: string }[];
  };
  plugs: Record<HotId, { name: string; summary: string; detail: string; className: string }>;
  item: { title: string; code: string; fields: [string, string][] };
  progress: {
    measured: string;
    percent: number;
    rule: string;
    weight: { label: string; percent: number };
    note?: string;
  };
  ranking: {
    method: string;
    fallback?: string;
    rows: { code: string; name: string; reason: string; picked: boolean }[];
    budget?: { label: string; used: number; total: number };
  };
  import: { source: string; steps: [string, string, string] };
}

const brl = (value: number) =>
  value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 });

export const APPS: AppInstance[] = [
  {
    id: 'concordia',
    name: 'Concordia',
    domain: 'Obras civis',
    icon: HardHat,
    tone: 'app-concordia',
    words: {
      atividade: 'etapa',
      atividades: 'etapas',
      weightLabel: (weight) => brl(weight),
      weightBasis: 'o valor orçado',
    },
    tree: {
      root: 'Drenagem pluvial',
      groups: [
        {
          name: 'Rede de galerias',
          leaves: [
            { code: '4.1.1', name: 'Escavação de vala', weight: 38750, target: 100 },
            { code: '4.1.2', name: 'Tubo PVC DN 150', weight: 61421, target: 65 },
            { code: '4.1.3', name: 'Boca de lobo', weight: 47040, target: 25 },
          ],
        },
        {
          name: 'Poços de visita',
          leaves: [{ code: '4.2.1', name: 'Poço de visita', weight: 19400, target: 40 }],
        },
      ],
    },
    precedence: {
      a: { code: '4.1.2', name: 'Tubo PVC DN 150' },
      fi: { code: '4.1.4', name: 'Reaterro de vala' },
      ii: { code: '4.1.3', name: 'Boca de lobo' },
    },
    measure: {
      item: { code: '4.1.3', name: 'Boca de lobo' },
      deadlineDay: 7,
      entries: [
        { day: 2, input: '20% executado', percent: 20 },
        { day: 5, input: '45% executado', percent: 45 },
        { day: 8, input: '60% executado', percent: 60 },
      ],
    },
    independence: {
      delayed: { code: '4.1.3', name: 'Boca de lobo' },
      descendant: { code: '7.2.1', name: 'Pavimento intertravado' },
      started: { code: '4.1.2', name: 'Tubo PVC DN 150' },
      blocked: { code: '4.1.4', name: 'Reaterro de vala', by: '4.1.2' },
      free: [
        { code: '6.1.1', name: 'Chapisco dos arrimos' },
        { code: '9.1.1', name: 'Preparo de solo' },
        { code: '11.1.1', name: 'Base de poste' },
      ],
    },
    apply: {
      trail: [
        { code: '4.1.2', name: 'Tubo PVC DN 150' },
        { code: '4.1.3', name: 'Boca de lobo' },
        { code: '4.1.4', name: 'Reaterro de vala' },
        { code: '7.2.1', name: 'Pavimento intertravado' },
        { code: '9.1.1', name: 'Preparo de solo' },
        { code: '6.1.1', name: 'Chapisco dos arrimos' },
      ],
      delayed: '4.1.3',
      chosen: '6.1.1',
      suggestions: [
        { code: '6.1.1', reason: 'Frente livre, sem disputar a equipe da drenagem' },
        { code: '9.1.1', reason: 'Não depende da rede de galerias' },
      ],
    },
    plugs: {
      recurso: {
        name: 'Serviço da planilha',
        summary: 'Composição SINAPI com quantidade, unidade e preço com BDI.',
        detail:
          'Cada etapa é um serviço da planilha orçamentária: composição SINAPI ou própria, unidade, quantidade orçada, preço unitário e BDI. O valor total com BDI é o que dá peso à etapa na obra.',
        className: 'AtividadeObra',
      },
      progresso: {
        name: 'Regra financeira',
        summary: 'Avanço pelo % executado; peso pelo valor orçado.',
        detail:
          'Quem mede informa o percentual executado, de 0 a 100%, e ele vira o avanço sem conversão. O peso da etapa é o valor orçado dela dividido pelo total orçado da obra.',
        className: 'RegraFinanceiraObra',
      },
      recomendacao: {
        name: 'Recomendação do canteiro',
        summary: 'IA escolhe o que adiantar; sem IA, os 3 de maior valor.',
        detail:
          'Envia as etapas livres e o motivo do atraso para uma IA, que escolhe o que adiantar e explica por quê. Sem chave de IA ou sem conexão, sugere as 3 etapas livres de maior valor orçado.',
        className: 'RecomendacaoCanteiroObra',
      },
      importacao: {
        name: 'Planilha orçamentária',
        summary: 'Planilha SINAPI (.xlsx) ou EAP em CSV.',
        detail:
          'Lê a planilha orçamentária SINAPI (.xlsx) ou uma EAP em CSV, monta macroetapas e serviços com BDI e confere o total de cada seção. As dependências não vêm no arquivo: são amarradas depois, na tela delas.',
        className: 'ImportadorPlanilhaSinapi · ImportadorEapCsv',
      },
    },
    item: {
      title: 'Tubo PVC série R DN 150 mm',
      code: '4.1.2',
      fields: [
        ['Banco', 'SINAPI 104166'],
        ['Unidade', 'm'],
        ['Quantidade', '380'],
        ['Valor com BDI', 'R$ 61.420,80'],
      ],
    },
    progress: {
      measured: 'Medição: 65% executado',
      percent: 65,
      rule: 'O percentual informado na medição é o avanço, de 0 a 100%.',
      weight: { label: 'R$ 61.420,80 de R$ 188.940,30 orçados', percent: 32.5 },
    },
    ranking: {
      method: 'Uma IA lê as etapas livres e o motivo do atraso e escolhe o que adiantar.',
      fallback: 'Sem IA disponível, sugere as 3 etapas livres de maior valor orçado.',
      rows: [
        {
          code: '6.1.1',
          name: 'Chapisco dos arrimos',
          reason: 'Frente livre, sem disputar a equipe da drenagem',
          picked: true,
        },
        {
          code: '9.1.1',
          name: 'Preparo de solo',
          reason: 'Não depende da rede de galerias',
          picked: true,
        },
        {
          code: '11.1.1',
          name: 'Base de poste',
          reason: 'A IA deixou para depois: o trecho ainda recebe pavimento',
          picked: false,
        },
      ],
    },
    import: {
      source: 'Planilha orçamentária SINAPI (.xlsx) ou EAP em CSV',
      steps: [
        'Obra, UF, fuso horário e empresa',
        'Macroetapas e serviços com BDI',
        'Fica vazio: as dependências são amarradas depois, na tela delas',
      ],
    },
  },
  {
    id: 'devflow',
    name: 'DevFlow',
    domain: 'Sprints de software',
    icon: GitPullRequestArrow,
    tone: 'app-devflow',
    words: {
      atividade: 'item',
      atividades: 'itens',
      weightLabel: (weight) => `${weight} pts`,
      weightBasis: 'os story points',
    },
    tree: {
      root: 'Portal de Autoatendimento',
      groups: [
        {
          name: 'EP-1 Autenticação e acesso',
          leaves: [
            { code: 'PA-101', name: 'Tela de login', weight: 5, target: 100 },
            { code: 'PA-102', name: 'Recuperar senha', weight: 3, target: 75 },
          ],
        },
        {
          name: 'EP-2 Pagamentos',
          leaves: [{ code: 'PA-201', name: 'Cobrança recorrente', weight: 8, target: 30 }],
        },
      ],
    },
    precedence: {
      a: { code: 'PA-101', name: 'Tela de login' },
      fi: { code: 'PA-102', name: 'Recuperar senha' },
      ii: { code: 'PA-103', name: 'Dois fatores' },
    },
    measure: {
      item: { code: 'PA-201', name: 'Cobrança recorrente' },
      deadlineDay: 7,
      entries: [
        { day: 2, input: '6 h de 30 h', percent: 20 },
        { day: 5, input: '14 h de 30 h', percent: 46.67 },
        { day: 8, input: '18 h de 30 h', percent: 60 },
      ],
    },
    independence: {
      delayed: { code: 'PA-201', name: 'Cobrança recorrente' },
      descendant: { code: 'PA-202', name: 'Conciliação bancária' },
      started: { code: 'PA-101', name: 'Tela de login' },
      blocked: { code: 'PA-102', name: 'Recuperar senha', by: 'PA-101' },
      free: [
        { code: 'PA-301', name: 'Contraste do tema escuro' },
        { code: 'PA-103', name: 'Dois fatores' },
        { code: 'PA-104', name: 'Expirar sessão inativa' },
      ],
    },
    apply: {
      trail: [
        { code: 'PA-101', name: 'Tela de login' },
        { code: 'PA-201', name: 'Cobrança recorrente' },
        { code: 'PA-202', name: 'Conciliação bancária' },
        { code: 'PA-102', name: 'Recuperar senha' },
        { code: 'PA-104', name: 'Expirar sessão inativa' },
        { code: 'PA-301', name: 'Contraste do tema escuro' },
      ],
      delayed: 'PA-201',
      chosen: 'PA-301',
      suggestions: [
        { code: 'PA-301', reason: 'Valor 8 em 2 pontos' },
        { code: 'PA-104', reason: 'Valor 5 em 3 pontos' },
      ],
    },
    plugs: {
      recurso: {
        name: 'Item do backlog',
        summary: 'História ou tarefa com story points, valor de negócio e critérios de aceite.',
        detail:
          'Cada item é uma história ou tarefa do backlog, com story points na escala de Fibonacci, valor de negócio, squad, branch, horas estimadas e critérios de aceite.',
        className: 'AtividadeDevFlow',
      },
      progresso: {
        name: 'Regra de story points',
        summary: 'Avanço por horas, travado em 99% sem aceite; peso por pontos.',
        detail:
          'Quem mede aponta as horas consumidas, e o avanço é horas sobre as estimadas. Sem os critérios de aceite, o item para em 99%; com eles, vai a 100%. O peso é a fração de story points do item.',
        className: 'RegraStoryPoints',
      },
      recomendacao: {
        name: 'Recomendação da sprint',
        summary: 'Mais valor por ponto primeiro, sem estourar a velocity.',
        detail:
          'Ordena os itens livres pelo valor de negócio por story point e vai sugerindo enquanto couberem na velocity da sprint. O que passaria da velocity fica de fora.',
        className: 'RecomendacaoSprintAgil',
      },
      importacao: {
        name: 'Backlog em JSON',
        summary: 'Épicos, itens e dependências num arquivo só.',
        detail:
          'Lê um backlog em JSON com épicos e itens. A lista “dependeDe” de cada item vira um vínculo FI, e o arquivo é recusado se repetir chaves ou formar um ciclo.',
        className: 'ImportadorBacklogJson',
      },
    },
    item: {
      title: 'Tela de login com e-mail e senha',
      code: 'PA-101',
      fields: [
        ['Story points', '5'],
        ['Valor de negócio', '8'],
        ['Horas estimadas', '16 h'],
        ['Critérios de aceite', 'Login válido redireciona'],
      ],
    },
    progress: {
      measured: 'Apontamento: 12 h de 16 h',
      percent: 75,
      rule: 'Horas consumidas sobre as estimadas. Sem os critérios de aceite, para em 99%; com eles, 100%.',
      weight: { label: '5 de 16 story points da sprint', percent: 31.3 },
      note: 'Trava em 99% até o aceite',
    },
    ranking: {
      method:
        'Ordena pelo valor de negócio por story point e vai enchendo a sprint sem passar da velocity.',
      rows: [
        {
          code: 'PA-301',
          name: 'Contraste do tema escuro',
          reason: 'Valor 8 em 2 pontos: 4,00 por ponto',
          picked: true,
        },
        {
          code: 'PA-104',
          name: 'Expirar sessão inativa',
          reason: 'Valor 5 em 3 pontos: 1,67 por ponto',
          picked: true,
        },
        {
          code: 'PA-103',
          name: 'Dois fatores',
          reason: 'Valor 13 em 8 pontos: não cabe no que sobrou da velocity',
          picked: false,
        },
      ],
      budget: { label: 'Velocity da sprint', used: 5, total: 10 },
    },
    import: {
      source: 'Backlog em JSON com épicos, itens e dependências',
      steps: [
        'Projeto, velocity e repositório',
        'Épicos e seus itens',
        'Cada “dependeDe” vira um vínculo FI',
      ],
    },
  },
  {
    id: 'thesisflow',
    name: 'ThesisFlow',
    domain: 'TCC e pesquisa',
    icon: GraduationCap,
    tone: 'app-thesisflow',
    words: {
      atividade: 'seção',
      atividades: 'seções',
      weightLabel: (weight) => `peso ${weight}`,
      weightBasis: 'o peso estimado da seção',
    },
    tree: {
      root: 'TCC · Mobilidade em cidades médias',
      groups: [
        {
          name: '2 Fundamentação teórica',
          leaves: [
            { code: '2.1', name: 'Revisão sistemática (SLR)', weight: 12, target: 100 },
            { code: '2.2', name: 'Modelos de transporte', weight: 8, target: 60 },
          ],
        },
        {
          name: '3 Método',
          leaves: [{ code: '3.2', name: 'Coleta com questionários', weight: 10, target: 20 }],
        },
      ],
    },
    precedence: {
      a: { code: '3.2', name: 'Coleta com questionários' },
      fi: { code: '4.1', name: 'Análise estatística' },
      ii: { code: '3.3', name: 'Tabulação das respostas' },
    },
    measure: {
      item: { code: '2.2', name: 'Modelos de transporte' },
      deadlineDay: 10,
      entries: [
        { day: 3, input: '4 de 10 páginas validadas', percent: 40 },
        { day: 7, input: '6 de 10 páginas validadas', percent: 60 },
        { day: 11, input: '8 de 10 páginas validadas', percent: 80 },
      ],
    },
    independence: {
      delayed: { code: '3.2', name: 'Coleta com questionários' },
      descendant: { code: '4.1', name: 'Análise estatística' },
      started: { code: '2.1', name: 'Revisão sistemática (SLR)' },
      blocked: { code: '3.3', name: 'Tabulação das respostas', by: '3.2' },
      free: [
        { code: '2.3', name: 'Trabalhos relacionados' },
        { code: '1.1', name: 'Introdução' },
        { code: '6.1', name: 'Referências ABNT' },
      ],
    },
    apply: {
      trail: [
        { code: '2.1', name: 'Revisão sistemática (SLR)' },
        { code: '3.2', name: 'Coleta com questionários' },
        { code: '4.1', name: 'Análise estatística' },
        { code: '3.3', name: 'Tabulação das respostas' },
        { code: '1.1', name: 'Introdução' },
        { code: '2.3', name: 'Trabalhos relacionados' },
        { code: '6.1', name: 'Referências ABNT' },
      ],
      delayed: '3.2',
      chosen: '2.3',
      suggestions: [
        { code: '2.3', reason: 'Fundamentação, peso 6' },
        { code: '1.1', reason: 'Textual, peso 4' },
      ],
    },
    plugs: {
      recurso: {
        name: 'Seção do trabalho',
        summary: 'Seção textual, empírica ou de formatação, com meta e peso estimado.',
        detail:
          'Cada seção tem um tipo (introdução, fundamentação, SLR, método, coleta, análise…), uma natureza (textual, empírica ou de formatação), uma meta em páginas ou unidades, o peso estimado e se depende de comitê de ética ou de cluster.',
        className: 'AtividadeThesisFlow',
      },
      progresso: {
        name: 'Meta de páginas',
        summary: 'Só conta o que o orientador validou; peso pelo peso estimado.',
        detail:
          'O estudante aponta páginas escritas ou unidades concluídas. Nas seções textuais, o avanço é páginas validadas pelo orientador sobre a meta; nas empíricas, unidades sobre a meta. O escrito nunca fica abaixo do validado, e o peso é o peso estimado da seção sobre o total.',
        className: 'RegraMetaPaginas',
      },
      recomendacao: {
        name: 'Frente teórica',
        summary: 'Fundamentação e SLR primeiro, nada que dependa de comitê ou cluster.',
        detail:
          'Quando a coleta ou o processamento atrasa, sugere seções teóricas independentes ainda sem texto: primeiro fundamentação e revisão sistemática, depois as textuais e por fim ABNT e referências, as de maior peso antes.',
        className: 'RecomendacaoFrenteTeorica',
      },
      importacao: {
        name: 'Sumário em Markdown',
        summary: 'O sumário do trabalho com metas e dependências, em Markdown ou JSON.',
        detail:
          'Lê o sumário com ## para blocos e ### para seções, cada uma com meta, natureza e “depende de”. A mesma base aceita a estrutura em JSON e recusa ciclos.',
        className: 'ImportadorSumarioMarkdown · ImportadorEstruturaTccJson',
      },
    },
    item: {
      title: 'Revisão sistemática da literatura',
      code: '2.1',
      fields: [
        ['Natureza', 'Textual'],
        ['Meta', '12 páginas'],
        ['Páginas validadas', '9'],
        ['Comitê ou cluster', 'Não'],
      ],
    },
    progress: {
      measured: 'Apontamento: 11 páginas escritas',
      percent: 75,
      rule: 'Páginas validadas pelo orientador sobre a meta. O que só foi escrito ainda não conta.',
      weight: { label: 'peso 12 de 60 do trabalho', percent: 20 },
      note: 'Conta só o validado',
    },
    ranking: {
      method:
        'Entre as seções livres, fica só a frente teórica sem texto: fundamentação e SLR primeiro, depois as textuais e por fim ABNT, as de maior peso antes.',
      rows: [
        {
          code: '2.3',
          name: 'Trabalhos relacionados',
          reason: 'Fundamentação, peso 6',
          picked: true,
        },
        {
          code: '1.1',
          name: 'Introdução',
          reason: 'Textual, peso 4',
          picked: true,
        },
        {
          code: '6.1',
          name: 'Referências ABNT',
          reason: 'Formatação, peso 2: passa do limite de duas sugestões',
          picked: false,
        },
      ],
    },
    import: {
      source: 'Sumário em Markdown ou JSON com blocos, seções e dependências',
      steps: [
        'Título, autor, orientador e programa',
        'Blocos (##) e suas seções (###)',
        'Cada “depende de” vira um vínculo FI',
      ],
    },
  },
];
