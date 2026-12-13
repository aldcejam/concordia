import type {
  BlocoPesquisa,
  EstadoSecao,
  EstruturaTccImportacao,
  NaturezaSecao,
  ResumoEstruturaTcc,
  SecaoPesquisa,
  TipoSecaoPesquisa,
} from '@/types/thesisflow';

export { corpoOk, erroDaConsulta } from '@/utils/respostaApi';

export function estadoDaSecao(secao: SecaoPesquisa, adiantaveis: ReadonlySet<string> = new Set()): EstadoSecao {
  if (secao.percentualAtual >= 100) return 'completed';
  if (adiantaveis.has(secao.id)) return 'accelerate';
  if (secao.bloqueada) return 'locked';
  if (secao.quantidadeExecutada > 0) return 'in_progress';
  return 'planned';
}

export const ROTULO_ESTADO: Record<EstadoSecao, string> = {
  completed: 'Concluída',
  in_progress: 'Em escrita',
  accelerate: 'Adiantável',
  locked: 'Bloqueada',
  planned: 'Planejada',
};

export const ROTULO_TIPO: Record<TipoSecaoPesquisa, string> = {
  TEXTUAL: 'Textual',
  EMPIRICA: 'Empírica',
  FORMATACAO: 'Formatação',
};

export const ROTULO_NATUREZA: Record<NaturezaSecao, string> = {
  FUNDAMENTACAO: 'Fundamentação',
  SLR: 'Revisão sistemática',
  TEXTO_GERAL: 'Texto',
  COLETA_CAMPO: 'Coleta de campo',
  BENCHMARK_CLUSTER: 'Benchmark no cluster',
  ANALISE_RESULTADOS: 'Análise de resultados',
  ABNT_BIBTEX: 'ABNT/BibTeX',
};

export const TIPOS_SECAO: TipoSecaoPesquisa[] = ['TEXTUAL', 'EMPIRICA', 'FORMATACAO'];
export const NATUREZAS_SECAO = Object.keys(ROTULO_NATUREZA) as NaturezaSecao[];

const numero = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 });

export const formatPercentual = (valor: number) => `${numero.format(valor)}%`;

const UNIDADES: Record<string, [string, string]> = {
  PAGINAS: ['página', 'páginas'],
  UNIDADES: ['unidade', 'unidades'],
  PARECER: ['parecer', 'pareceres'],
  RESPOSTAS: ['resposta', 'respostas'],
  EXECUCOES: ['execução', 'execuções'],
  TABELAS: ['tabela', 'tabelas'],
};

export function rotuloUnidade(unidade: string, quantidade = 2): string {
  const [singular, plural] = UNIDADES[unidade.toUpperCase()] ?? [unidade.toLowerCase(), unidade.toLowerCase()];
  return quantidade === 1 ? singular : plural;
}

export const formatQuantidade = (valor: number, unidade: string) => `${numero.format(valor)} ${rotuloUnidade(unidade, valor)}`;

export function resumoDoAvanco(secao: SecaoPesquisa): string {
  if (secao.medidaEmPaginas) {
    return `${secao.paginasValidadas}/${formatQuantidade(secao.metaQuantidade, 'PAGINAS')} validadas`;
  }
  return `${secao.quantidadeExecutada}/${formatQuantidade(secao.metaQuantidade, secao.unidadeMedida)}`;
}

export interface BlocoTrilha {
  id: string;
  bloco: BlocoPesquisa | null;
  secoes: SecaoPesquisa[];
}

export function agruparPorBloco(blocos: BlocoPesquisa[], secoes: SecaoPesquisa[]): BlocoTrilha[] {
  const ids = new Set(blocos.map((bloco) => bloco.id));
  const grupos: BlocoTrilha[] = blocos.map((bloco) => ({
    id: bloco.id,
    bloco,
    secoes: secoes.filter((secao) => secao.idBloco === bloco.id),
  }));
  const semBloco = secoes.filter((secao) => !secao.idBloco || !ids.has(secao.idBloco));
  if (semBloco.length > 0) grupos.push({ id: 'sem-bloco', bloco: null, secoes: semBloco });
  return grupos;
}

export function previsaoPercentualSecao(
  secao: Pick<SecaoPesquisa, 'medidaEmPaginas' | 'metaQuantidade' | 'paginasValidadas'>,
  quantidade: number,
  paginasValidadas: number = secao.paginasValidadas,
): number {
  if (secao.metaQuantidade <= 0) return 0;
  const concluido = secao.medidaEmPaginas ? paginasValidadas : quantidade;
  return Math.min(100, (concluido / secao.metaQuantidade) * 100);
}

export type ResultadoAnaliseEstrutura =
  | { ok: true; estrutura: EstruturaTccImportacao; resumo: ResumoEstruturaTcc }
  | { ok: false; erro: string };

const eString = (valor: unknown): valor is string => typeof valor === 'string' && valor.trim() !== '';
const eNumero = (valor: unknown): valor is number => typeof valor === 'number' && Number.isFinite(valor);
const medidaEmPaginas = (tipo: TipoSecaoPesquisa | undefined) => tipo !== 'EMPIRICA';

function resumir(estrutura: EstruturaTccImportacao): ResultadoAnaliseEstrutura {
  if (!eString(estrutura.titulo)) return { ok: false, erro: 'Informe o título do trabalho.' };
  if (!eString(estrutura.orientador)) return { ok: false, erro: 'Informe o orientador do trabalho.' };
  if (estrutura.blocos.length === 0) return { ok: false, erro: 'Informe ao menos um bloco com seções.' };

  const codigos = new Set<string>();
  const dependencias: { de: string; codigo: string }[] = [];
  let secoes = 0;
  let metaPaginas = 0;
  for (const bloco of estrutura.blocos) {
    if (codigos.has(bloco.codigo)) return { ok: false, erro: `O código ${bloco.codigo} aparece mais de uma vez.` };
    codigos.add(bloco.codigo);
    for (const secao of bloco.secoes ?? []) {
      if (codigos.has(secao.codigo)) return { ok: false, erro: `O código ${secao.codigo} aparece mais de uma vez.` };
      codigos.add(secao.codigo);
      if (!eNumero(secao.meta) || secao.meta <= 0) return { ok: false, erro: `${secao.codigo}: a meta deve ser maior que zero.` };
      if (secao.tipo !== undefined && !TIPOS_SECAO.includes(secao.tipo)) {
        return { ok: false, erro: `${secao.codigo}: tipo deve ser TEXTUAL, EMPIRICA ou FORMATACAO.` };
      }
      if (secao.natureza !== undefined && !NATUREZAS_SECAO.includes(secao.natureza)) {
        return { ok: false, erro: `${secao.codigo}: natureza "${secao.natureza}" desconhecida.` };
      }
      if (medidaEmPaginas(secao.tipo)) {
        if (secao.unidade !== undefined && secao.unidade.toUpperCase() !== 'PAGINAS') {
          return { ok: false, erro: `${secao.codigo}: seções textuais e de formatação são medidas em páginas.` };
        }
        metaPaginas += secao.meta;
      }
      secoes += 1;
      for (const alvo of secao.dependeDe ?? []) dependencias.push({ de: secao.codigo, codigo: alvo });
    }
  }
  if (secoes === 0) return { ok: false, erro: 'A estrutura do trabalho não tem nenhuma seção.' };
  const desconhecida = dependencias.find((dependencia) => !codigos.has(dependencia.codigo));
  if (desconhecida) return { ok: false, erro: `${desconhecida.de} depende de "${desconhecida.codigo}", que não existe na estrutura.` };

  return {
    ok: true,
    estrutura,
    resumo: {
      titulo: estrutura.titulo,
      orientador: estrutura.orientador,
      autor: estrutura.autor,
      blocos: estrutura.blocos.length,
      secoes,
      dependencias: dependencias.length,
      metaPaginas,
    },
  };
}

export function analisarEstruturaJson(texto: string): ResultadoAnaliseEstrutura {
  if (texto.trim() === '') return { ok: false, erro: 'Cole ou envie o JSON da estrutura do trabalho.' };
  let bruto: unknown;
  try {
    bruto = JSON.parse(texto);
  } catch (error) {
    return { ok: false, erro: `JSON inválido${error instanceof Error ? ` (${error.message})` : ''}.` };
  }
  if (typeof bruto !== 'object' || bruto === null || Array.isArray(bruto)) {
    return { ok: false, erro: 'A estrutura deve ser um objeto JSON com titulo, orientador e blocos.' };
  }
  const estrutura = bruto as Record<string, unknown>;
  if (!Array.isArray(estrutura.blocos)) return { ok: false, erro: 'Informe os blocos do trabalho em "blocos".' };
  for (const [indice, bloco] of estrutura.blocos.entries()) {
    const b = bloco as Record<string, unknown> | null;
    if (!b || typeof b !== 'object') return { ok: false, erro: `blocos[${indice}] deve ser um objeto.` };
    if (!eString(b.codigo) || !eString(b.nome)) return { ok: false, erro: `blocos[${indice}]: "codigo" e "nome" são obrigatórios.` };
    if (b.secoes !== undefined && !Array.isArray(b.secoes)) return { ok: false, erro: `${b.codigo}: "secoes" deve ser uma lista.` };
    for (const [i, secao] of ((b.secoes as unknown[] | undefined) ?? []).entries()) {
      const s = secao as Record<string, unknown> | null;
      if (!s || typeof s !== 'object' || !eString(s.codigo) || !eString(s.titulo)) {
        return { ok: false, erro: `${b.codigo}.secoes[${i}]: "codigo" e "titulo" são obrigatórios.` };
      }
    }
  }
  return resumir(bruto as EstruturaTccImportacao);
}

const SECAO = /^###\s+\[([^\]]+)]\s*(.*)$/;
const BLOCO = /^##\s+\[([^\]]+)]\s*(.*)$/;
const CHAVES_SECAO = new Set(['tipo', 'natureza', 'meta', 'unidade', 'peso', 'comite', 'cluster', 'dependede']);

export function analisarSumarioMarkdown(texto: string): ResultadoAnaliseEstrutura {
  if (texto.trim() === '') return { ok: false, erro: 'Cole ou envie o arquivo Markdown do sumário.' };
  const linhas = texto.replace(/\r\n?/g, '\n').split('\n');
  const cabecalho: Record<string, string> = {};
  let i = 0;
  while (i < linhas.length && linhas[i].trim() === '') i += 1;
  if (linhas[i]?.trim() === '---') {
    const abertura = i + 1;
    let fechado = false;
    for (i += 1; i < linhas.length; i += 1) {
      const linha = linhas[i].trim();
      if (linha === '---') {
        fechado = true;
        i += 1;
        break;
      }
      const separador = linha.indexOf(':');
      if (linha && !linha.startsWith('#') && separador > 0) {
        cabecalho[linha.slice(0, separador).trim().toLowerCase()] = linha.slice(separador + 1).trim().replace(/^(["'])(.*)\1$/, '$2');
      }
    }
    if (!fechado) return { ok: false, erro: `Linha ${abertura}: o cabeçalho aberto com '---' não foi fechado.` };
  }

  const blocos: EstruturaTccImportacao['blocos'] = [];
  for (; i < linhas.length; i += 1) {
    const linha = linhas[i].trim();
    const numeroLinha = i + 1;
    const secao = SECAO.exec(linha);
    const bloco = BLOCO.exec(linha);
    if (secao) {
      const atual = blocos.at(-1);
      if (!atual) return { ok: false, erro: `Linha ${numeroLinha}: a seção [${secao[1]}] aparece antes de qualquer bloco.` };
      const [titulo, ...pares] = secao[2].split('|');
      const metadados: Record<string, string> = {};
      for (const par of pares) {
        if (par.trim() === '') continue;
        const igual = par.indexOf('=');
        const chave = par.slice(0, igual).trim().toLowerCase();
        if (igual <= 0 || !CHAVES_SECAO.has(chave)) {
          return { ok: false, erro: `Linha ${numeroLinha}: metadado "${par.trim()}" inválido em [${secao[1]}].` };
        }
        metadados[chave] = par.slice(igual + 1).trim();
      }
      const meta = Number((metadados.meta ?? '').replace(',', '.'));
      if (metadados.meta === undefined || !Number.isFinite(meta)) {
        return { ok: false, erro: `Linha ${numeroLinha}: a seção [${secao[1]}] precisa de meta=<páginas ou unidades>.` };
      }
      atual.secoes!.push({
        codigo: secao[1].trim(),
        titulo: titulo.trim(),
        tipo: metadados.tipo?.toUpperCase() as TipoSecaoPesquisa | undefined,
        natureza: metadados.natureza?.toUpperCase() as NaturezaSecao | undefined,
        meta,
        unidade: metadados.unidade,
        peso: metadados.peso === undefined ? undefined : Number(metadados.peso.replace(',', '.')),
        comite: ['true', 'sim', 's', '1'].includes((metadados.comite ?? '').toLowerCase()),
        cluster: ['true', 'sim', 's', '1'].includes((metadados.cluster ?? '').toLowerCase()),
        dependeDe: (metadados.dependede ?? '').split(',').map((codigo) => codigo.trim()).filter(Boolean),
      });
    } else if (bloco) {
      blocos.push({ codigo: bloco[1].trim(), nome: bloco[2].trim(), secoes: [] });
    } else if (linha.startsWith('##')) {
      return { ok: false, erro: `Linha ${numeroLinha}: use '## [COD] Nome' ou '### [COD] Título | chave=valor'.` };
    } else if (/^#\s+/.test(linha) && cabecalho.titulo === undefined) {
      cabecalho.titulo = linha.replace(/^#\s+/, '');
    }
  }
  if (blocos.length === 0) return { ok: false, erro: 'O Markdown não tem nenhum bloco (## [COD] Nome).' };
  return resumir({
    titulo: cabecalho.titulo ?? '',
    autor: cabecalho.autor,
    orientador: cabecalho.orientador ?? '',
    programa: cabecalho.programa,
    blocos,
  });
}
