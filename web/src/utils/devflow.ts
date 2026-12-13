import type {
  BacklogImportacao,
  BacklogItem,
  Epico,
  EstadoNoBacklog,
  ResumoBacklogImportacao,
} from '@/types/devflow';

export { corpoOk, erroDaConsulta } from '@/utils/respostaApi';

export function estadoDoItem(item: BacklogItem, adiantaveis: ReadonlySet<string> = new Set()): EstadoNoBacklog {
  if (item.percentualAtual >= 100) return 'completed';
  if (adiantaveis.has(item.id)) return 'accelerate';
  if (item.bloqueada) return 'locked';
  if (item.horasConsumidas > 0) return 'in_progress';
  return 'planned';
}

export const ROTULO_ESTADO: Record<EstadoNoBacklog, string> = {
  completed: 'Concluído',
  in_progress: 'Em execução',
  accelerate: 'Adiantável',
  locked: 'Bloqueado',
  planned: 'Planejado',
};

export interface SecaoTrilha {
  id: string;
  epico: Epico | null;
  itens: BacklogItem[];
}

export function agruparPorEpico(epicos: Epico[], itens: BacklogItem[]): SecaoTrilha[] {
  const idsEpicos = new Set(epicos.map((epico) => epico.id));
  const secoes: SecaoTrilha[] = epicos.map((epico) => ({
    id: epico.id,
    epico,
    itens: itens.filter((item) => item.idEpico === epico.id),
  }));
  const semEpico = itens.filter((item) => !item.idEpico || !idsEpicos.has(item.idEpico));
  if (semEpico.length > 0) secoes.push({ id: 'sem-epico', epico: null, itens: semEpico });
  return secoes.filter((secao) => secao.itens.length > 0 || secao.epico !== null);
}

export const formatHoras = (valor: number) =>
  `${new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 }).format(valor)}h`;

export const formatPercentual = (valor: number) =>
  `${new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 }).format(valor)}%`;

export function previsaoPercentual(horas: number, estimadas: number, criteriosAtendidos: boolean): number {
  if (estimadas <= 0) return 0;
  const bruto = Math.min(100, (horas / estimadas) * 100);
  return criteriosAtendidos ? bruto : Math.min(99, bruto);
}

export type ResultadoAnaliseBacklog =
  | { ok: true; backlog: BacklogImportacao; resumo: ResumoBacklogImportacao }
  | { ok: false; erro: string };

const eString = (valor: unknown): valor is string => typeof valor === 'string' && valor.trim() !== '';
const eNumero = (valor: unknown): valor is number => typeof valor === 'number' && Number.isFinite(valor);

export function analisarBacklogJson(texto: string): ResultadoAnaliseBacklog {
  if (texto.trim() === '') return { ok: false, erro: 'Cole ou envie o JSON do backlog.' };

  let bruto: unknown;
  try {
    bruto = JSON.parse(texto);
  } catch (error) {
    const detalhe = error instanceof Error ? ` (${error.message})` : '';
    return { ok: false, erro: `JSON inválido${detalhe}.` };
  }

  if (typeof bruto !== 'object' || bruto === null || Array.isArray(bruto)) {
    return { ok: false, erro: 'O backlog deve ser um objeto JSON com nome, velocityPontos e epicos.' };
  }
  const backlog = bruto as Record<string, unknown>;
  if (!eString(backlog.nome)) return { ok: false, erro: 'Campo "nome" é obrigatório.' };
  if (!eNumero(backlog.velocityPontos) || backlog.velocityPontos <= 0) {
    return { ok: false, erro: 'Campo "velocityPontos" deve ser um número maior que zero.' };
  }
  if (!Array.isArray(backlog.epicos) || backlog.epicos.length === 0) {
    return { ok: false, erro: 'Informe ao menos um épico em "epicos".' };
  }

  const chavesItens = new Set<string>();
  const dependenciasDeclaradas: { de: string; chave: string }[] = [];
  let totalItens = 0;
  let storyPoints = 0;

  for (const [indiceEpico, epicoBruto] of backlog.epicos.entries()) {
    const epico = epicoBruto as Record<string, unknown> | null;
    const rotuloEpico = `epicos[${indiceEpico}]`;
    if (!epico || typeof epico !== 'object') return { ok: false, erro: `${rotuloEpico} deve ser um objeto.` };
    if (!eString(epico.chave)) return { ok: false, erro: `${rotuloEpico}: "chave" é obrigatória.` };
    if (!eString(epico.nome)) return { ok: false, erro: `${rotuloEpico}: "nome" é obrigatório.` };
    const itens = epico.itens ?? [];
    if (!Array.isArray(itens)) return { ok: false, erro: `${rotuloEpico}: "itens" deve ser uma lista.` };

    for (const [indiceItem, itemBruto] of itens.entries()) {
      const item = itemBruto as Record<string, unknown> | null;
      const rotulo = `${rotuloEpico}.itens[${indiceItem}]`;
      if (!item || typeof item !== 'object') return { ok: false, erro: `${rotulo} deve ser um objeto.` };
      if (!eString(item.chave)) return { ok: false, erro: `${rotulo}: "chave" é obrigatória.` };
      if (!eString(item.titulo)) return { ok: false, erro: `${rotulo} (${item.chave}): "titulo" é obrigatório.` };
      if (!eNumero(item.storyPoints)) return { ok: false, erro: `${rotulo} (${item.chave}): "storyPoints" é obrigatório.` };
      if (!eNumero(item.horasEstimadas) || item.horasEstimadas <= 0) {
        return { ok: false, erro: `${rotulo} (${item.chave}): "horasEstimadas" deve ser maior que zero.` };
      }
      if (item.tipo !== undefined && item.tipo !== 'HISTORIA' && item.tipo !== 'TAREFA') {
        return { ok: false, erro: `${rotulo} (${item.chave}): "tipo" deve ser HISTORIA ou TAREFA.` };
      }
      if (chavesItens.has(item.chave)) return { ok: false, erro: `Chave de item duplicada: ${item.chave}.` };
      chavesItens.add(item.chave);
      totalItens += 1;
      storyPoints += item.storyPoints;
      if (item.dependeDe !== undefined) {
        if (!Array.isArray(item.dependeDe) || !item.dependeDe.every(eString)) {
          return { ok: false, erro: `${rotulo} (${item.chave}): "dependeDe" deve ser uma lista de chaves.` };
        }
        for (const alvo of item.dependeDe as string[]) dependenciasDeclaradas.push({ de: item.chave, chave: alvo });
      }
    }
  }

  const desconhecida = dependenciasDeclaradas.find((dependencia) => !chavesItens.has(dependencia.chave));
  if (desconhecida) {
    return { ok: false, erro: `${desconhecida.de} depende de "${desconhecida.chave}", que não existe no backlog.` };
  }

  return {
    ok: true,
    backlog: bruto as BacklogImportacao,
    resumo: {
      nome: backlog.nome,
      velocityPontos: backlog.velocityPontos,
      repositorio: typeof backlog.repositorio === 'string' ? backlog.repositorio : undefined,
      epicos: backlog.epicos.length,
      itens: totalItens,
      dependencias: dependenciasDeclaradas.length,
      storyPoints,
    },
  };
}
