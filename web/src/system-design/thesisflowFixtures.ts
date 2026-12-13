import type {
  AnaliseAtrasoPesquisa,
  BlocoPesquisa,
  DependenciaPesquisa,
  ProjetoPesquisa,
  SecaoPesquisa,
} from '@/types/thesisflow';

export const projetoPesquisaFixture: ProjetoPesquisa = {
  id: 'tcc-1',
  titulo: 'Avaliação empírica de frameworks orientados a objetos',
  status: 'EM_ANDAMENTO',
  autor: 'Marina Souza',
  orientador: 'Prof. Uirá Kulesza',
  programa: 'PPgSC / DIMAp-UFRN',
  totalSecoes: 7,
  totalMetaPaginas: 51,
  totalPaginasValidadas: 24,
  progresso: 31.2,
};

export const projetoPesquisaVazioFixture: ProjetoPesquisa = {
  id: 'tcc-2',
  titulo: 'Dissertação — planejamento',
  status: 'EM_PLANEJAMENTO',
  autor: null,
  orientador: 'Profa. Orientadora',
  programa: null,
  totalSecoes: 0,
  totalMetaPaginas: 0,
  totalPaginasValidadas: 0,
  progresso: 0,
};

export const blocosPesquisaFixture: BlocoPesquisa[] = [
  { id: 'cap-1', codigo: 'CAP-1', nome: 'Fundamentação e revisão da literatura', ementa: 'Base conceitual e mapeamento sistemático', progressoConsolidado: 72.7 },
  { id: 'cap-2', codigo: 'CAP-2', nome: 'Metodologia e pesquisa empírica', ementa: 'Comitê de ética, questionário e benchmarks', progressoConsolidado: 18.8 },
  { id: 'cap-3', codigo: 'CAP-3', nome: 'Normalização e fechamento', ementa: null, progressoConsolidado: 0 },
];

const secao = (parcial: Partial<SecaoPesquisa> & Pick<SecaoPesquisa, 'id' | 'codigo' | 'titulo'>): SecaoPesquisa => ({
  tipo: 'TEXTUAL',
  natureza: 'TEXTO_GERAL',
  idBloco: 'cap-1',
  metaQuantidade: 10,
  unidadeMedida: 'PAGINAS',
  pesoEstimado: 10,
  requerComiteEtica: false,
  requerCluster: false,
  medidaEmPaginas: true,
  quantidadeExecutada: 0,
  paginasValidadas: 0,
  percentualAtual: 0,
  peso: 10,
  bloqueada: false,
  bloqueadaPor: [],
  ...parcial,
});

export const secaoConcluidaFixture = secao({
  id: 'sec-1-1',
  codigo: 'SEC-1.1',
  titulo: 'Fundamentação teórica',
  natureza: 'FUNDAMENTACAO',
  metaQuantidade: 18,
  pesoEstimado: 18,
  quantidadeExecutada: 19,
  paginasValidadas: 18,
  percentualAtual: 100,
});

export const secaoEmEscritaFixture = secao({
  id: 'sec-1-2',
  codigo: 'SEC-1.2',
  titulo: 'Revisão sistemática da literatura (SLR)',
  natureza: 'SLR',
  metaQuantidade: 15,
  pesoEstimado: 15,
  quantidadeExecutada: 12,
  paginasValidadas: 6,
  percentualAtual: 40,
});

export const secaoComiteFixture = secao({
  id: 'sec-2-1',
  codigo: 'SEC-2.1',
  titulo: 'Aprovação no comitê de ética (CEP)',
  tipo: 'EMPIRICA',
  natureza: 'COLETA_CAMPO',
  idBloco: 'cap-2',
  metaQuantidade: 1,
  unidadeMedida: 'PARECER',
  pesoEstimado: 6,
  requerComiteEtica: true,
  medidaEmPaginas: false,
});

export const secaoBloqueadaFixture = secao({
  id: 'sec-2-2',
  codigo: 'SEC-2.2',
  titulo: 'Aplicação do questionário',
  tipo: 'EMPIRICA',
  natureza: 'COLETA_CAMPO',
  idBloco: 'cap-2',
  metaQuantidade: 50,
  unidadeMedida: 'RESPOSTAS',
  pesoEstimado: 12,
  medidaEmPaginas: false,
  bloqueada: true,
  bloqueadaPor: ['SEC-2.1'],
});

export const secaoBenchmarkFixture = secao({
  id: 'sec-2-3',
  codigo: 'SEC-2.3',
  titulo: 'Benchmarks no cluster',
  tipo: 'EMPIRICA',
  natureza: 'BENCHMARK_CLUSTER',
  idBloco: 'cap-2',
  metaQuantidade: 10,
  unidadeMedida: 'EXECUCOES',
  pesoEstimado: 10,
  requerCluster: true,
  medidaEmPaginas: false,
  quantidadeExecutada: 3,
  percentualAtual: 30,
});

export const secaoAbntFixture = secao({
  id: 'sec-3-1',
  codigo: 'SEC-3.1',
  titulo: 'ABNT e referências BibTeX',
  tipo: 'FORMATACAO',
  natureza: 'ABNT_BIBTEX',
  idBloco: 'cap-3',
  metaQuantidade: 10,
  pesoEstimado: 10,
});

export const secaoConclusaoFixture = secao({
  id: 'sec-3-2',
  codigo: 'SEC-3.2',
  titulo: 'Conclusão e trabalhos futuros',
  idBloco: 'cap-3',
  metaQuantidade: 8,
  pesoEstimado: 8,
  bloqueada: true,
  bloqueadaPor: ['SEC-2.2'],
});

export const secoesPesquisaFixture: SecaoPesquisa[] = [
  secaoConcluidaFixture,
  secaoEmEscritaFixture,
  secaoComiteFixture,
  secaoBloqueadaFixture,
  secaoBenchmarkFixture,
  secaoAbntFixture,
  secaoConclusaoFixture,
];

export const dependenciasPesquisaFixture: DependenciaPesquisa[] = [
  { id: 'dep-1', idPredecessora: 'sec-2-1', predecessora: 'SEC-2.1', idSucessora: 'sec-2-2', sucessora: 'SEC-2.2', tipo: 'FI', obrigatoria: true },
  { id: 'dep-2', idPredecessora: 'sec-2-2', predecessora: 'SEC-2.2', idSucessora: 'sec-3-2', sucessora: 'SEC-3.2', tipo: 'FI', obrigatoria: true },
];

export const analiseAtrasoComiteFixture: AnaliseAtrasoPesquisa = {
  capituloAtrasadoId: 'sec-2-1',
  capituloAtrasadoCodigo: 'SEC-2.1',
  capituloAtrasadoTitulo: 'Aprovação no comitê de ética (CEP)',
  motivo: 'O CEP adiou a reunião de avaliação',
  diasAtraso: 20,
  parecer: 'Atraso no comitê de ética em SEC-2.1: 1 frente(s) teórica(s) sem dependência dela, priorizando fundamentação e SLR antes de ABNT/BibTeX.',
  sugestoes: [
    {
      capituloId: 'sec-3-1',
      codigo: 'SEC-3.1',
      titulo: 'ABNT e referências BibTeX',
      justificativa: 'Não depende de SEC-2.1 nem de comitê ou cluster. Frente de ABNT/BibTeX com meta de 10 páginas.',
    },
  ],
};

export const sumarioMarkdownFixture = `---
titulo: Avaliação empírica de frameworks orientados a objetos
autor: Marina Souza
orientador: Prof. Uirá Kulesza
programa: PPgSC / DIMAp-UFRN
---

## [CAP-1] Fundamentação e revisão da literatura
> Base conceitual e mapeamento sistemático
### [SEC-1.1] Fundamentação teórica | tipo=TEXTUAL | natureza=FUNDAMENTACAO | meta=18
### [SEC-1.2] Revisão sistemática (SLR) | tipo=TEXTUAL | natureza=SLR | meta=15

## [CAP-2] Metodologia e pesquisa empírica
### [SEC-2.1] Aprovação no comitê de ética | tipo=EMPIRICA | meta=1 | unidade=PARECER | peso=6 | comite=true
### [SEC-2.2] Aplicação do questionário | tipo=EMPIRICA | meta=50 | unidade=RESPOSTAS | peso=12 | dependeDe=SEC-2.1
### [SEC-2.3] Benchmarks no cluster | tipo=EMPIRICA | natureza=BENCHMARK_CLUSTER | meta=10 | unidade=EXECUCOES | peso=10 | cluster=true

## [CAP-3] Normalização e fechamento
### [SEC-3.1] ABNT e referências BibTeX | tipo=FORMATACAO | meta=10
### [SEC-3.2] Conclusão e trabalhos futuros | meta=8 | dependeDe=SEC-2.2
`;
