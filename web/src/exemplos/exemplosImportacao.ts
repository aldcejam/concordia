import orcamentoSintetico from './orcamentoSintetico.json';

export interface CampoExemplo {
  nome: string;
  obrigatorio?: boolean;
  descricao: string;
}

export type ConteudoExemplo =
  | { tipo: 'texto'; texto: string; linguagem: 'json' | 'markdown' | 'csv' }
  | {
      tipo: 'tabela';
      acima: [string, string][];
      colunas: string[];
      colunasMoeda?: string[];
      linhas: (string | number | null)[][];
    };

export interface ExemploArquivo {
  id: string;
  rotulo: string;
  descricao: string;
  arquivo: { nome: string; tipoMime: string; /** Arquivo estático em `public/`; sem ele, o download sai do texto. */ url?: string };
  conteudo: ConteudoExemplo;
  campos: CampoExemplo[];
  regras?: string[];
}

export const EXEMPLO_PLANILHA_SINTETICA: ExemploArquivo = {
  id: 'planilha-sintetica',
  rotulo: 'Planilha sintética (.xlsx)',
  descricao:
    'Orçamento em Excel com uma linha por item. Linhas sem unidade e quantidade viram as macroetapas da EAP; as demais viram as etapas da trilha.',
  arquivo: {
    nome: orcamentoSintetico.arquivo,
    tipoMime: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    url: `/exemplos/${orcamentoSintetico.arquivo}`,
  },
  conteudo: {
    tipo: 'tabela',
    acima: [
      ['Obra', orcamentoSintetico.obra],
      ['BDI', orcamentoSintetico.bdi],
    ],
    colunas: orcamentoSintetico.colunas,
    colunasMoeda: ['Valor Unit.', 'Total'],
    linhas: orcamentoSintetico.linhas,
  },
  campos: [
    { nome: 'Item', obrigatorio: true, descricao: 'Código EAP numérico (1, 1.1, 1.1.2). Define a hierarquia.' },
    { nome: 'Descrição', obrigatorio: true, descricao: 'Nome do serviço ou da macroetapa.' },
    { nome: 'Und', obrigatorio: true, descricao: 'Unidade de medida (m², m³, kg, un). Vazia nas macroetapas.' },
    { nome: 'Quant.', obrigatorio: true, descricao: 'Quantidade orçada. Vazia nas macroetapas.' },
    {
      nome: 'Valor Unit. ou Total',
      obrigatorio: true,
      descricao: 'Ao menos um dos dois. Com BDI informado e sem Total, o valor unitário recebe o BDI.',
    },
    { nome: 'Código / Banco', descricao: 'Composição de referência (ex.: código SINAPI) e a base de preço.' },
    { nome: 'Obra / BDI', descricao: 'Acima do cabeçalho, com o valor na célula ao lado. A obra sugere a descrição.' },
  ],
  regras: [
    'O cabeçalho pode estar em qualquer uma das 30 primeiras linhas; os nomes aceitam sinônimos (Qtd, Unid, Preço unitário…).',
    'Linhas de subtotal, vazias ou de rodapé, sem código EAP na coluna Item, são ignoradas.',
    'A exportação analítica de orçamentos SINAPI (blocos "Composição" com a linha "Quant. =>") também é aceita como está.',
    'Os códigos SINAPI do exemplo são ilustrativos.',
  ],
};

export const EXEMPLO_EAP_CSV: ExemploArquivo = {
  id: 'eap-csv',
  rotulo: 'EAP em CSV',
  descricao:
    'Só a estrutura da obra, sem valores: separado por ponto e vírgula, como o Excel em português salva. Pesos e totais ficam zerados.',
  arquivo: { nome: 'eap-exemplo.csv', tipoMime: 'text/csv' },
  conteudo: {
    tipo: 'texto',
    linguagem: 'csv',
    texto: `item;codigo;descricao;unidade;quantidade
1;;SERVIÇOS PRELIMINARES;;
1.1;98459;Tapume com telha metálica;m²;120
1.2;93584;Depósito em canteiro de obra;m²;18
2;;FUNDAÇÕES;;
2.1;96523;Escavação manual para bloco de coroamento;m³;32,5
2.2;94965;Concreto fck 25 MPa, preparo mecânico;m³;22
3;;ESTRUTURA;;
3.1;;Pilares;;
3.1.1;92775;Armação de pilar com aço CA-50 de 10 mm;kg;1450
3.1.2;92873;Lançamento de concreto em pilares;m³;36
`,
  },
  campos: [
    { nome: 'item', obrigatorio: true, descricao: 'Numeração da EAP (1, 1.1, 1.1.1). O pai precisa vir antes e ser um grupo.' },
    { nome: 'codigo', descricao: 'Código da composição. Vazio: a linha é um grupo da EAP; preenchido: é uma etapa.' },
    { nome: 'descricao', obrigatorio: true, descricao: 'Nome do grupo ou da etapa.' },
    { nome: 'unidade', descricao: 'Obrigatória nas etapas (linhas com código).' },
    { nome: 'quantidade', descricao: 'Obrigatória nas etapas. Aceita 1.234,56 e 1234.56.' },
  ],
  regras: [
    'A primeira linha precisa ser exatamente o cabeçalho item;codigo;descricao;unidade;quantidade.',
    'Toda linha tem as cinco colunas, mesmo vazias (por isso os ";;" no fim dos grupos).',
    'Textos com ponto e vírgula vão entre aspas.',
  ],
};

export const EXEMPLO_BACKLOG_JSON: ExemploArquivo = {
  id: 'backlog-json',
  rotulo: 'Backlog (JSON)',
  descricao:
    'O backlog da sprint, com épicos e itens. Cada item vira um nó da trilha; as horas estimadas são a meta do apontamento.',
  arquivo: { nome: 'backlog-exemplo.json', tipoMime: 'application/json' },
  conteudo: {
    tipo: 'texto',
    linguagem: 'json',
    texto: `${JSON.stringify(
      {
        nome: 'App de Agendamentos — Sprint 7',
        velocityPontos: 30,
        repositorio: 'github.com/exemplo/app-agendamentos',
        epicos: [
          {
            chave: 'EP-1',
            nome: 'Cadastro e acesso',
            objetivo: 'Permitir que o cliente crie a conta e entre no app',
            itens: [
              {
                chave: 'AG-101',
                titulo: 'Cadastro com e-mail',
                descricao: 'Formulário de cadastro com confirmação por e-mail',
                tipo: 'HISTORIA',
                storyPoints: 5,
                valorNegocio: 8,
                squad: 'Squad Web',
                branch: 'feature/AG-101-cadastro',
                horasEstimadas: 16,
                criteriosAceite: ['E-mail duplicado é recusado', 'Link de confirmação expira em 24 h'],
              },
              {
                chave: 'AG-102',
                titulo: 'Login com sessão persistente',
                tipo: 'HISTORIA',
                storyPoints: 3,
                squad: 'Squad Web',
                horasEstimadas: 10,
                dependeDe: ['AG-101'],
              },
            ],
          },
          {
            chave: 'EP-2',
            nome: 'Agenda',
            itens: [
              {
                chave: 'AG-201',
                titulo: 'Tabela de horários no banco',
                tipo: 'TAREFA',
                storyPoints: 2,
                squad: 'Squad API',
                horasEstimadas: 6,
              },
              {
                chave: 'AG-202',
                titulo: 'Escolher horário disponível',
                tipo: 'HISTORIA',
                storyPoints: 8,
                valorNegocio: 13,
                squad: 'Squad Web',
                horasEstimadas: 24,
                dependeDe: ['AG-102', 'AG-201'],
              },
            ],
          },
        ],
      },
      null,
      2,
    )}\n`,
  },
  campos: [
    { nome: 'nome', obrigatorio: true, descricao: 'Nome do projeto ou da sprint.' },
    { nome: 'velocityPontos', obrigatorio: true, descricao: 'Story points que o time entrega por sprint (maior que zero).' },
    { nome: 'repositorio', descricao: 'Endereço do repositório, só informativo.' },
    { nome: 'epicos[].chave / nome', obrigatorio: true, descricao: 'Identificador e nome do épico. "objetivo" é opcional.' },
    { nome: 'itens[].chave', obrigatorio: true, descricao: 'Identificador único do item no backlog inteiro (ex.: AG-101).' },
    { nome: 'itens[].titulo', obrigatorio: true, descricao: 'Título do item.' },
    { nome: 'itens[].storyPoints', obrigatorio: true, descricao: 'Tamanho do item em story points.' },
    { nome: 'itens[].horasEstimadas', obrigatorio: true, descricao: 'Horas previstas (maior que zero): a meta do apontamento.' },
    { nome: 'itens[].tipo', descricao: 'HISTORIA (padrão) ou TAREFA.' },
    { nome: 'itens[].dependeDe', descricao: 'Chaves dos itens que precisam terminar antes. Viram dependências fim-início.' },
    {
      nome: 'itens[].valorNegocio, squad, branch, descricao, criteriosAceite',
      descricao: 'Opcionais. A squad entra na sugestão de adiantamento quando um item atrasa.',
    },
  ],
};

export const EXEMPLO_SUMARIO_MARKDOWN: ExemploArquivo = {
  id: 'sumario-markdown',
  rotulo: 'Sumário (Markdown)',
  descricao:
    'O sumário do trabalho, com metadados em cada seção. "##" abre um bloco (capítulo ou parte) e "###" uma seção controlada.',
  arquivo: { nome: 'sumario-exemplo.md', tipoMime: 'text/markdown' },
  conteudo: {
    tipo: 'texto',
    linguagem: 'markdown',
    texto: `---
titulo: Uso de aplicativos de transporte por estudantes universitários
autor: Ana Pereira
orientador: Profa. Carla Mendes
programa: Bacharelado em Sistemas de Informação
---

## [CAP-1] Introdução e fundamentação
> Contexto, problema de pesquisa e base teórica
### [SEC-1.1] Introdução | tipo=TEXTUAL | natureza=TEXTO_GERAL | meta=6
### [SEC-1.2] Fundamentação teórica | tipo=TEXTUAL | natureza=FUNDAMENTACAO | meta=15
### [SEC-1.3] Revisão sistemática da literatura | tipo=TEXTUAL | natureza=SLR | meta=12
Busca em três bases, com protocolo e critérios de inclusão.

## [CAP-2] Pesquisa de campo
### [SEC-2.1] Aprovação no comitê de ética | tipo=EMPIRICA | meta=1 | unidade=PARECER | peso=5 | comite=true
### [SEC-2.2] Aplicação do questionário | tipo=EMPIRICA | natureza=COLETA_CAMPO | meta=120 | unidade=RESPOSTAS | peso=10 | dependeDe=SEC-2.1
### [SEC-2.3] Análise dos resultados | tipo=TEXTUAL | natureza=ANALISE_RESULTADOS | meta=10 | dependeDe=SEC-2.2

## [CAP-3] Fechamento
### [SEC-3.1] Conclusão | tipo=TEXTUAL | meta=5 | dependeDe=SEC-2.3
### [SEC-3.2] Normalização ABNT e referências | tipo=FORMATACAO | natureza=ABNT_BIBTEX | meta=4
`,
  },
  campos: [
    { nome: 'titulo, orientador', obrigatorio: true, descricao: 'No cabeçalho entre "---". "autor" e "programa" são opcionais.' },
    { nome: '## [COD] Nome', obrigatorio: true, descricao: 'Bloco do trabalho. Uma linha "> texto" logo abaixo vira a ementa.' },
    { nome: '### [COD] Título | …', obrigatorio: true, descricao: 'Seção controlada; os metadados vêm depois de "|", como chave=valor.' },
    { nome: 'meta', obrigatorio: true, descricao: 'Páginas a escrever (textual e formatação) ou unidades a concluir (empírica).' },
    { nome: 'tipo', descricao: 'TEXTUAL (padrão), EMPIRICA ou FORMATACAO. Textual e formatação são medidas em páginas validadas.' },
    {
      nome: 'natureza',
      descricao:
        'FUNDAMENTACAO, SLR, TEXTO_GERAL, COLETA_CAMPO, BENCHMARK_CLUSTER, ANALISE_RESULTADOS ou ABNT_BIBTEX. Orienta a sugestão de adiantamento.',
    },
    { nome: 'unidade', descricao: 'Nas empíricas: PARECER, RESPOSTAS, EXECUCOES, TABELAS ou UNIDADES.' },
    { nome: 'peso', descricao: 'Peso da seção no progresso. Sem ele, vale a própria meta.' },
    { nome: 'comite / cluster', descricao: 'true quando a seção depende do comitê de ética ou do cluster de computação.' },
    { nome: 'dependeDe', descricao: 'Códigos das seções que precisam terminar antes, separados por vírgula.' },
  ],
  regras: [
    'Uma linha de texto comum logo depois de uma seção vira a descrição dela.',
    'Comentários <!-- … --> e linhas em branco são ignorados.',
  ],
};

export const EXEMPLO_ESTRUTURA_JSON: ExemploArquivo = {
  id: 'estrutura-json',
  rotulo: 'Estrutura (JSON)',
  descricao: 'A mesma estrutura do sumário, em JSON. Útil quando o sumário sai de outra ferramenta.',
  arquivo: { nome: 'estrutura-exemplo.json', tipoMime: 'application/json' },
  conteudo: {
    tipo: 'texto',
    linguagem: 'json',
    texto: `${JSON.stringify(
      {
        titulo: 'Uso de aplicativos de transporte por estudantes universitários',
        autor: 'Ana Pereira',
        orientador: 'Profa. Carla Mendes',
        programa: 'Bacharelado em Sistemas de Informação',
        blocos: [
          {
            codigo: 'CAP-1',
            nome: 'Introdução e fundamentação',
            ementa: 'Contexto, problema de pesquisa e base teórica',
            secoes: [
              { codigo: 'SEC-1.1', titulo: 'Introdução', tipo: 'TEXTUAL', natureza: 'TEXTO_GERAL', meta: 6 },
              { codigo: 'SEC-1.2', titulo: 'Fundamentação teórica', tipo: 'TEXTUAL', natureza: 'FUNDAMENTACAO', meta: 15 },
            ],
          },
          {
            codigo: 'CAP-2',
            nome: 'Pesquisa de campo',
            secoes: [
              {
                codigo: 'SEC-2.1',
                titulo: 'Aprovação no comitê de ética',
                tipo: 'EMPIRICA',
                meta: 1,
                unidade: 'PARECER',
                peso: 5,
                comite: true,
              },
              {
                codigo: 'SEC-2.2',
                titulo: 'Aplicação do questionário',
                tipo: 'EMPIRICA',
                natureza: 'COLETA_CAMPO',
                meta: 120,
                unidade: 'RESPOSTAS',
                peso: 10,
                dependeDe: ['SEC-2.1'],
              },
            ],
          },
          {
            codigo: 'CAP-3',
            nome: 'Fechamento',
            secoes: [
              { codigo: 'SEC-3.1', titulo: 'Conclusão', tipo: 'TEXTUAL', meta: 5, dependeDe: ['SEC-2.2'] },
              { codigo: 'SEC-3.2', titulo: 'Normalização ABNT e referências', tipo: 'FORMATACAO', natureza: 'ABNT_BIBTEX', meta: 4 },
            ],
          },
        ],
      },
      null,
      2,
    )}\n`,
  },
  campos: [
    { nome: 'titulo, orientador', obrigatorio: true, descricao: 'Identificação do trabalho. "autor" e "programa" são opcionais.' },
    { nome: 'blocos[].codigo / nome', obrigatorio: true, descricao: 'Capítulo ou parte do trabalho. "ementa" é opcional.' },
    { nome: 'secoes[].codigo / titulo', obrigatorio: true, descricao: 'Seção controlada; o código é único no trabalho.' },
    { nome: 'secoes[].meta', obrigatorio: true, descricao: 'Páginas (textual e formatação) ou unidades (empírica), maior que zero.' },
    {
      nome: 'secoes[].tipo, natureza, unidade, peso, comite, cluster, dependeDe',
      descricao: 'Os mesmos significados dos metadados do Markdown; dependeDe é uma lista de códigos.',
    },
  ],
};
