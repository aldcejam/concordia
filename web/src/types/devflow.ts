import type { NodeStatus } from '@/types/timeline';

export type StatusProjetoSoftware = 'EM_ANDAMENTO' | 'CONCLUIDA' | 'CANCELADA' | 'EM_PLANEJAMENTO' | 'PAUSADA';
export type TipoItemBacklog = 'HISTORIA' | 'TAREFA';
export type TipoDependenciaBacklog = 'FI' | 'II' | 'FF';

export interface ProjetoSoftware {
  id: string;
  descricao: string;
  status: StatusProjetoSoftware;
  velocityPontos: number;
  repositorio?: string | null;
  totalStoryPoints: number;
  progresso: number;
}

export interface Epico {
  id: string;
  chave: string;
  nome: string;
  objetivo?: string | null;
  progressoConsolidado: number;
}

export interface BacklogItem {
  id: string;
  chave: string;
  titulo: string;
  tipo?: TipoItemBacklog | null;
  idEpico?: string | null;
  storyPoints: number;
  valorNegocio?: number | null;
  squad?: string | null;
  branch?: string | null;
  horasEstimadas: number;
  horasConsumidas: number;
  criteriosAtendidos: boolean;
  percentualAtual: number;
  peso?: number | null;
  bloqueada: boolean;
  bloqueadaPor: string[];
}

export interface DependenciaBacklog {
  id: string;
  idPredecessora: string;
  predecessora: string;
  idSucessora: string;
  sucessora: string;
  tipo: TipoDependenciaBacklog;
  obrigatoria: boolean;
}

export interface SugestaoAdiantamento {
  itemId: string;
  chave: string;
  titulo: string;
  justificativa: string;
}

export interface AnaliseAtrasoSprint {
  itemAtrasadoId: string;
  itemAtrasadoChave: string;
  itemAtrasadoTitulo: string;
  motivo: string;
  diasAtraso: number;
  parecer?: string | null;
  sugestoes: SugestaoAdiantamento[];
}

export interface ApontamentoValores {
  horasConsumidas: number;
  observacao?: string;
  motivoAtraso?: string;
  diasAtraso?: number;
}

export type EstadoNoBacklog = Extract<NodeStatus, 'completed' | 'in_progress' | 'accelerate' | 'locked' | 'planned'>;

export interface BacklogImportacao {
  nome: string;
  velocityPontos: number;
  repositorio?: string;
  epicos: {
    chave: string;
    nome: string;
    objetivo?: string;
    itens?: {
      chave: string;
      titulo: string;
      descricao?: string;
      tipo?: TipoItemBacklog;
      storyPoints: number;
      valorNegocio?: number;
      squad?: string;
      branch?: string;
      horasEstimadas: number;
      criteriosAceite?: string[];
      dependeDe?: string[];
    }[];
  }[];
}

export interface ResumoBacklogImportacao {
  nome: string;
  velocityPontos: number;
  repositorio?: string;
  epicos: number;
  itens: number;
  dependencias: number;
  storyPoints: number;
}
