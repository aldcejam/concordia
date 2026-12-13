import type { NodeStatus } from '@/types/timeline';

export type StatusProjetoPesquisa = 'EM_ANDAMENTO' | 'CONCLUIDA' | 'CANCELADA' | 'EM_PLANEJAMENTO' | 'PAUSADA';
export type TipoSecaoPesquisa = 'TEXTUAL' | 'EMPIRICA' | 'FORMATACAO';
export type NaturezaSecao =
  | 'FUNDAMENTACAO'
  | 'SLR'
  | 'TEXTO_GERAL'
  | 'COLETA_CAMPO'
  | 'BENCHMARK_CLUSTER'
  | 'ANALISE_RESULTADOS'
  | 'ABNT_BIBTEX';
export type TipoDependenciaPesquisa = 'FI' | 'II' | 'FF';

export interface ProjetoPesquisa {
  id: string;
  titulo: string;
  status: StatusProjetoPesquisa;
  autor?: string | null;
  orientador: string;
  programa?: string | null;
  totalSecoes: number;
  totalMetaPaginas: number;
  totalPaginasValidadas: number;
  progresso: number;
}

export interface BlocoPesquisa {
  id: string;
  codigo: string;
  nome: string;
  ementa?: string | null;
  progressoConsolidado: number;
}

export interface SecaoPesquisa {
  id: string;
  codigo: string;
  titulo: string;
  tipo: TipoSecaoPesquisa;
  natureza: NaturezaSecao;
  idBloco?: string | null;
  metaQuantidade: number;
  unidadeMedida: string;
  pesoEstimado: number;
  requerComiteEtica: boolean;
  requerCluster: boolean;
  medidaEmPaginas: boolean;
  quantidadeExecutada: number;
  paginasValidadas: number;
  percentualAtual: number;
  peso?: number | null;
  bloqueada: boolean;
  bloqueadaPor: string[];
}

export interface DependenciaPesquisa {
  id: string;
  idPredecessora: string;
  predecessora: string;
  idSucessora: string;
  sucessora: string;
  tipo: TipoDependenciaPesquisa;
  obrigatoria: boolean;
}

export interface SugestaoCapitulo {
  capituloId: string;
  codigo: string;
  titulo: string;
  justificativa: string;
}

export interface AnaliseAtrasoPesquisa {
  capituloAtrasadoId: string;
  capituloAtrasadoCodigo: string;
  capituloAtrasadoTitulo: string;
  motivo: string;
  diasAtraso: number;
  parecer?: string | null;
  sugestoes: SugestaoCapitulo[];
}

export interface ApontamentoPesquisaValores {
  quantidadeExecutada: number;
  observacao?: string;
  motivoAtraso?: string;
  diasAtraso?: number;
}

export interface ValidacaoOrientadorValores {
  paginasValidadas: number;
  observacao?: string;
}

export type EstadoSecao = Extract<NodeStatus, 'completed' | 'in_progress' | 'accelerate' | 'locked' | 'planned'>;

export interface EstruturaTccImportacao {
  titulo: string;
  autor?: string;
  orientador: string;
  programa?: string;
  blocos: {
    codigo: string;
    nome: string;
    ementa?: string;
    secoes?: {
      codigo: string;
      titulo: string;
      descricao?: string;
      tipo?: TipoSecaoPesquisa;
      natureza?: NaturezaSecao;
      meta: number;
      unidade?: string;
      peso?: number;
      comite?: boolean;
      cluster?: boolean;
      dependeDe?: string[];
    }[];
  }[];
}

export interface ResumoEstruturaTcc {
  titulo: string;
  orientador: string;
  autor?: string;
  blocos: number;
  secoes: number;
  dependencias: number;
  metaPaginas: number;
}
