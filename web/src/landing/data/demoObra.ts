/**
 * Obra fictícia usada em toda a demonstração. Os números fecham entre si: a soma dos serviços dá o total com
 * BDI do resumo de importação, e as dependências determinam bloqueios e liberações nas três telas.
 */
import type { NoEap, ResumoImportacao } from '@/types/importacao';
import type { DependenciaListada, EtapaDependencias, TipoDependencia } from '@/types/dependencias';
import type { AnaliseAtrasoResult } from '@/components/molecules/SugestaoAtrasoModal';

export const OBRA_NOME = 'INFRAESTRUTURA E URBANIZAÇÃO — CAMPUS NORTE';
export const ARQUIVO_NOME = 'orcamento_campus_norte.xlsx';
const BDI = 20.74;

interface ItemSpec {
  nome: string;
  unidade: string;
  quantidade: number;
  banco?: string;
  codigo?: string;
  valor?: number;
  progresso?: number;
}

interface SubSpec {
  nome: string;
  /** Quantidade de serviços gerados a partir da lista base (os nomes se repetem por trecho). */
  quantidade?: number;
  itens: ItemSpec[];
}

interface MacroSpec {
  nome: string;
  valor: number;
  progresso: number;
  subs: SubSpec[];
}

const item = (nome: string, unidade: string, quantidade: number): ItemSpec => ({ nome, unidade, quantidade });

const MACROS: MacroSpec[] = [
  {
    nome: 'SERVIÇOS PRELIMINARES',
    valor: 114163.19,
    progresso: 100,
    subs: [
      { nome: 'CANTEIRO', itens: [item('PLACA DE OBRA EM CHAPA GALVANIZADA', 'm²', 4.5), item('PLACA DE LICENCIAMENTO', 'm²', 0.96), item('TAPUME EM TELHA METÁLICA', 'm²', 220)] },
      { nome: 'LOCAÇÃO E LIGAÇÕES', itens: [item('LOCAÇÃO TOPOGRÁFICA DA OBRA', 'm²', 4500), item('LIGAÇÃO PROVISÓRIA DE ÁGUA', 'un', 1), item('LIGAÇÃO PROVISÓRIA DE ENERGIA', 'un', 1)] },
    ],
  },
  {
    nome: 'MOVIMENTO DE TERRA',
    valor: 96402.55,
    progresso: 100,
    subs: [
      {
        nome: 'TERRAPLENAGEM',
        quantidade: 5,
        itens: [item('ESCAVAÇÃO E CARGA DE MATERIAL DE 1ª CATEGORIA', 'm³', 1850), item('ATERRO COMPACTADO COM SOLO DE EMPRÉSTIMO', 'm³', 940), item('REGULARIZAÇÃO E COMPACTAÇÃO DO SUBLEITO', 'm²', 3200)],
      },
      { nome: 'LIMPEZA DO TERRENO', quantidade: 4, itens: [item('ROÇADO E DESTOCAMENTO', 'm²', 5200), item('REMOÇÃO DE ENTULHO', 'm³', 120)] },
    ],
  },
  {
    nome: 'FUNDAÇÃO / CONTENÇÃO',
    valor: 225687.75,
    progresso: 100,
    subs: [
      {
        nome: 'FUNDAÇÕES',
        quantidade: 8,
        itens: [item('ESCAVAÇÃO MANUAL PARA BLOCO DE COROAMENTO', 'm³', 64), item('ESTACA ESCAVADA DN 30 CM', 'm', 380), item('ARMAÇÃO DE BLOCO EM AÇO CA-50', 'kg', 2900), item('CONCRETO FCK 25 MPA PARA BLOCOS', 'm³', 48)],
      },
      {
        nome: 'CONTENÇÕES',
        quantidade: 6,
        itens: [item('MURO DE ARRIMO EM CONCRETO CICLÓPICO', 'm³', 210), item('DRENO DE AREIA PARA ARRIMO', 'm', 160), item('IMPERMEABILIZAÇÃO DE MURO DE ARRIMO', 'm²', 540)],
      },
    ],
  },
  {
    nome: 'DRENAGEM PLUVIAL',
    valor: 188940.3,
    progresso: 0,
    subs: [
      {
        nome: 'REDE DE GALERIAS',
        itens: [
          { nome: 'ESCAVAÇÃO MECANIZADA DE VALA', unidade: 'm³', quantidade: 420, banco: 'SINAPI', codigo: '93358', valor: 38750, progresso: 100 },
          { nome: 'TUBO PVC SÉRIE R DN 150 MM PARA DRENAGEM PLUVIAL', unidade: 'm', quantidade: 380, banco: 'SINAPI', codigo: '104166', valor: 61420.8, progresso: 65 },
          { nome: 'CAIXA DE BOCA DE LOBO SIMPLES COM GRELHA ARTICULADA', unidade: 'un', quantidade: 12, banco: 'SINAPI', codigo: '101618', valor: 47040, progresso: 25 },
          { nome: 'REATERRO COMPACTADO DE VALA EM CAMADAS DE 20 CM', unidade: 'm³', quantidade: 310, banco: 'SINAPI', codigo: '96995', valor: 22329.5, progresso: 0 },
        ],
      },
      {
        nome: 'POÇOS DE VISITA',
        itens: [{ nome: 'POÇO DE VISITA EM ALVENARIA ATÉ 1,5 M', unidade: 'un', quantidade: 4, banco: 'Próprio', codigo: 'SERV04.0031', valor: 19400, progresso: 0 }],
      },
    ],
  },
  {
    nome: 'REDE DE ESGOTO',
    valor: 132774.18,
    progresso: 0,
    subs: [
      { nome: 'COLETORES', quantidade: 6, itens: [item('COLETOR DE ESGOTO EM PVC OCRE DN 150 MM', 'm', 460), item('CAIXA DE INSPEÇÃO EM ALVENARIA', 'un', 14), item('ASSENTAMENTO DE COLETOR EM VALA', 'm', 460)] },
      { nome: 'LIGAÇÕES', quantidade: 5, itens: [item('LIGAÇÃO PREDIAL DE ESGOTO', 'un', 9), item('ENSAIO DE ESTANQUEIDADE DA REDE', 'm', 460)] },
    ],
  },
  {
    nome: 'MUROS E VEDAÇÕES',
    valor: 157220.64,
    progresso: 0,
    subs: [
      { nome: 'REVESTIMENTO DOS ARRIMOS', quantidade: 8, itens: [item('CHAPISCO EM MUROS DE ARRIMO', 'm²', 620), item('REBOCO DE MUROS DE ARRIMO', 'm²', 620), item('PINTURA ACRÍLICA EM MUROS', 'm²', 620)] },
      { nome: 'ALVENARIA DE VEDAÇÃO', quantidade: 8, itens: [item('ALVENARIA DE VEDAÇÃO EM BLOCO CERÂMICO', 'm²', 380), item('VERGA E CONTRAVERGA PRÉ-MOLDADA', 'm', 96)] },
    ],
  },
  {
    nome: 'PAVIMENTAÇÃO',
    valor: 318605.92,
    progresso: 0,
    subs: [
      { nome: 'BASE E SUB-BASE', quantidade: 8, itens: [item('SUB-BASE DE SOLO ESTABILIZADO', 'm³', 640), item('BASE DE BRITA GRADUADA', 'm³', 480), item('IMPRIMAÇÃO COM ASFALTO DILUÍDO', 'm²', 3200)] },
      { nome: 'REVESTIMENTO', quantidade: 10, itens: [item('PAVIMENTO EM BLOCO INTERTRAVADO 8 CM', 'm²', 3200), item('MEIO-FIO EM CONCRETO PRÉ-MOLDADO', 'm', 820), item('SARJETA EM CONCRETO', 'm', 820)] },
    ],
  },
  {
    nome: 'PISO',
    valor: 441859.78,
    progresso: 0,
    subs: [
      { nome: 'CALÇADAS', quantidade: 11, itens: [item('CONTRAPISO EM CONCRETO 5 CM', 'm²', 1900), item('PISO EM CONCRETO DESEMPENADO', 'm²', 1900), item('PISO TÁTIL DE ALERTA E DIRECIONAL', 'm²', 210)] },
      { nome: 'RAMPAS E ACESSOS', quantidade: 10, itens: [item('RAMPA DE ACESSIBILIDADE EM CONCRETO', 'un', 18), item('CORRIMÃO EM AÇO INOX', 'm', 140)] },
    ],
  },
  {
    nome: 'PAISAGISMO',
    valor: 61330.4,
    progresso: 0,
    subs: [
      { nome: 'GRAMADOS', quantidade: 6, itens: [item('PREPARO DE SOLO COM TERRA VEGETAL', 'm³', 260), item('PLANTIO DE GRAMA ESMERALDA EM PLACAS', 'm²', 2600)] },
      { nome: 'ARBORIZAÇÃO', quantidade: 6, itens: [item('PLANTIO DE ÁRVORE NATIVA H=2 M', 'un', 60), item('TUTOR DE MADEIRA PARA MUDA', 'un', 60)] },
    ],
  },
  {
    nome: 'ILUMINAÇÃO EXTERNA',
    valor: 120996.5,
    progresso: 0,
    subs: [
      { nome: 'POSTEAMENTO', quantidade: 8, itens: [item('BASE DE CONCRETO PARA POSTE', 'un', 24), item('POSTE METÁLICO CÔNICO 7 M', 'un', 24), item('LUMINÁRIA LED 100 W', 'un', 24)] },
      { nome: 'CABEAMENTO', quantidade: 8, itens: [item('ELETRODUTO PEAD ENTERRADO', 'm', 1300), item('CABO DE COBRE 10 MM²', 'm', 2600), item('CAIXA DE PASSAGEM EM ALVENARIA', 'un', 24)] },
    ],
  },
];

interface Servico {
  codigoEap: string;
  macro: number;
  sub: number;
  nome: string;
  macroetapa: string;
  unidade: string;
  quantidade: number;
  banco?: string;
  codigo?: string;
  valor: number;
  progresso: number;
}

const round2 = (value: number) => Math.round(value * 100) / 100;

function expandirServicos(): Servico[] {
  return MACROS.flatMap((macro, macroIndex) => {
    const geradas = macro.subs.flatMap((sub, subIndex) => {
      const total = sub.quantidade ?? sub.itens.length;
      return Array.from({ length: total }, (_, index) => {
        const base = sub.itens[index % sub.itens.length];
        const trecho = Math.floor(index / sub.itens.length);
        return {
          codigoEap: `${macroIndex + 1}.${subIndex + 1}.${index + 1}`,
          macro: macroIndex + 1,
          sub: subIndex + 1,
          nome: trecho > 0 ? `${base.nome} (TRECHO ${trecho + 1})` : base.nome,
          macroetapa: `${macro.nome} › ${sub.nome}`,
          unidade: base.unidade,
          quantidade: base.quantidade,
          banco: base.banco,
          codigo: base.codigo,
          valor: base.valor ?? 0,
          progresso: base.progresso ?? macro.progresso,
        };
      });
    });
    // Serviços sem valor explícito dividem o valor da macroetapa; o último absorve o arredondamento.
    const semValor = geradas.filter((servico) => servico.valor === 0);
    if (semValor.length > 0) {
      const unitario = round2(macro.valor / semValor.length);
      semValor.forEach((servico, index) => {
        servico.valor = index === semValor.length - 1 ? round2(macro.valor - unitario * (semValor.length - 1)) : unitario;
      });
    }
    return geradas;
  });
}

const SERVICOS = expandirServicos();
const VALOR_TOTAL = round2(SERVICOS.reduce((total, servico) => total + servico.valor, 0));
const peso = (valor: number) => (valor / VALOR_TOTAL) * 100;
const etapaId = (codigoEap: string) => `etapa-${codigoEap}`;
const servico = (codigoEap: string) => SERVICOS.find((s) => s.codigoEap === codigoEap)!;

/* ---------- UC-OBR-001: resumo da importação ---------- */

function arvoreEap(): NoEap[] {
  return MACROS.map((macro, macroIndex) => {
    const codigoMacro = `${macroIndex + 1}`;
    const filhos = macro.subs.map((sub, subIndex) => {
      const codigoSub = `${codigoMacro}.${subIndex + 1}`;
      const servicos = SERVICOS.filter((s) => s.macro === macroIndex + 1 && s.sub === subIndex + 1);
      const valorSub = round2(servicos.reduce((total, s) => total + s.valor, 0));
      return {
        codigoEap: codigoSub,
        nome: sub.nome,
        itemServico: false,
        valorTotal: valorSub,
        pesoPercentual: peso(valorSub),
        quantidadeItens: servicos.length,
        filhos: servicos.map((s) => ({
          codigoEap: s.codigoEap,
          nome: s.nome,
          itemServico: true,
          banco: s.banco ?? null,
          codigoComposicao: s.codigo ?? null,
          unidade: s.unidade,
          quantidade: s.quantidade,
          valorTotal: s.valor,
          pesoPercentual: peso(s.valor),
          quantidadeItens: 1,
          filhos: [],
        })),
      };
    });
    return {
      codigoEap: codigoMacro,
      nome: macro.nome,
      itemServico: false,
      valorTotal: macro.valor,
      pesoPercentual: peso(macro.valor),
      quantidadeItens: filhos.reduce((total, filho) => total + (filho.quantidadeItens ?? 0), 0),
      filhos,
    };
  });
}

const PROPRIAS = SERVICOS.filter((s) => s.banco === 'Próprio').length + 40;

export const RESUMO_IMPORTACAO: ResumoImportacao = {
  formato: 'Planilha analítica (composições SINAPI)',
  nomeObra: OBRA_NOME,
  percentualBdi: BDI,
  totalItens: SERVICOS.length,
  totalMacroetapas: MACROS.length,
  totalSubetapas: MACROS.reduce((total, macro) => total + macro.subs.length, 0),
  composicoesProprias: PROPRIAS,
  valorTotalSemBdi: round2(VALOR_TOTAL / (1 + BDI / 100)),
  valorTotalComBdi: VALOR_TOTAL,
  somaPesos: 100,
  valida: true,
  erros: [],
  avisos: [`${PROPRIAS} item(ns) cadastrado(s) como composição própria (sem código de banco oficial).`],
  eap: arvoreEap(),
};

/* ---------- UC-OBR-006: dependências ---------- */

interface DepSpec {
  id: string;
  pred: string;
  succ: string;
  tipo: TipoDependencia;
  lag: number;
}

const DEPS_INICIAIS: DepSpec[] = [
  { id: 'dep-1', pred: '3.2.1', succ: '6.1.1', tipo: 'FI', lag: 0 },
  { id: 'dep-2', pred: '4.1.1', succ: '4.1.2', tipo: 'FI', lag: 0 },
  { id: 'dep-3', pred: '4.1.2', succ: '4.1.3', tipo: 'II', lag: 2 },
];
const DEP_NOVA: DepSpec = { id: 'dep-4', pred: '4.1.2', succ: '4.1.4', tipo: 'FI', lag: 0 };

const satisfeita = (dep: DepSpec) => {
  const progresso = servico(dep.pred).progresso;
  return dep.tipo === 'II' ? progresso > 0 : progresso >= 100;
};
const bloqueia = (dep: DepSpec) => dep.tipo !== 'FF' && !satisfeita(dep);

function etapasDependencias(deps: DepSpec[]): EtapaDependencias[] {
  return SERVICOS.map((s) => {
    const predecessoras = deps.filter((dep) => dep.succ === s.codigoEap);
    const sucessoras = deps.filter((dep) => dep.pred === s.codigoEap);
    const vinculo = (dep: DepSpec, outra: string) => ({
      dependenciaId: dep.id,
      etapaId: etapaId(outra),
      codigoEap: outra,
      nome: servico(outra).nome,
      tipo: dep.tipo,
      desfasamentoDias: dep.lag,
      obrigatoria: true,
      satisfeita: satisfeita(dep),
    });
    return {
      id: etapaId(s.codigoEap),
      codigoEap: s.codigoEap,
      nome: s.nome,
      macroetapa: s.macroetapa,
      percentualExecutado: s.progresso,
      bloqueada: predecessoras.some(bloqueia),
      predecessoras: predecessoras.map((dep) => vinculo(dep, dep.pred)),
      sucessoras: sucessoras.map((dep) => vinculo(dep, dep.succ)),
    };
  });
}

function dependenciasListadas(deps: DepSpec[]): DependenciaListada[] {
  return deps.map((dep) => ({
    id: dep.id,
    predecessora: { id: etapaId(dep.pred), codigoEap: dep.pred, nome: servico(dep.pred).nome },
    sucessora: { id: etapaId(dep.succ), codigoEap: dep.succ, nome: servico(dep.succ).nome },
    tipo: dep.tipo,
    desfasamentoDias: dep.lag,
    obrigatoria: true,
    satisfeita: satisfeita(dep),
  }));
}

export const ETAPAS_ANTES = etapasDependencias(DEPS_INICIAIS);
export const ETAPAS_DEPOIS = etapasDependencias([...DEPS_INICIAIS, DEP_NOVA]);
export const DEPENDENCIAS_ANTES = dependenciasListadas(DEPS_INICIAIS);
export const DEPENDENCIAS_DEPOIS = dependenciasListadas([...DEPS_INICIAIS, DEP_NOVA]);
export const VINCULO_CRIADO = `${DEP_NOVA.succ} agora depende de ${DEP_NOVA.pred} (${DEP_NOVA.tipo}).`;

/* ---------- UC-OBR-002/004/005: trilha ---------- */

export interface TrailPredecessora {
  codigoEap: string;
  nome: string;
  satisfeita: boolean;
  obrigatoria: boolean;
}

/** Mesmos campos de EtapaResponse que a TimelinePage lê. */
export interface TrailStage {
  id: string;
  codigoEap: string;
  nome: string;
  macroetapa: string;
  percentualExecutado: number;
  quantidadeOrcada: number;
  quantidadeExecutada: number;
  unidadeOrcamento: string;
  valorUnitarioOrcado: number;
  valorTotalOrcado: number;
  bloqueada: boolean;
  predecessoras: TrailPredecessora[];
}

function trilha(deps: DepSpec[]): TrailStage[] {
  return SERVICOS.map((s) => {
    const predecessoras = deps.filter((dep) => dep.succ === s.codigoEap);
    return {
      id: etapaId(s.codigoEap),
      codigoEap: s.codigoEap,
      nome: s.nome,
      macroetapa: s.macroetapa,
      percentualExecutado: s.progresso,
      quantidadeOrcada: s.quantidade,
      quantidadeExecutada: round2((s.quantidade * s.progresso) / 100),
      unidadeOrcamento: s.unidade,
      valorUnitarioOrcado: round2(s.valor / s.quantidade),
      valorTotalOrcado: s.valor,
      bloqueada: predecessoras.some(bloqueia),
      predecessoras: predecessoras.map((dep) => ({
        codigoEap: dep.pred,
        nome: servico(dep.pred).nome,
        satisfeita: satisfeita(dep),
        obrigatoria: true,
      })),
    };
  });
}

export const ETAPA_SELECIONADA_ID = etapaId(DEP_NOVA.succ);
export const ETAPA_ATRASADA_ID = etapaId('4.1.3');
export const ETAPA_ADIANTADA_ID = etapaId('6.1.1');
export const MACRO_DRENAGEM = '4';

export const TRILHA = trilha([...DEPS_INICIAIS, DEP_NOVA]);

/** Ordem da trilha depois de adiantar: a etapa escolhida entra logo após a atrasada (UC-OBR-005). */
export const TRILHA_REORDENADA: TrailStage[] = (() => {
  const lista = TRILHA.filter((stage) => stage.id !== ETAPA_ADIANTADA_ID);
  const adiantada = TRILHA.find((stage) => stage.id === ETAPA_ADIANTADA_ID)!;
  const posicao = lista.findIndex((stage) => stage.id === ETAPA_ATRASADA_ID);
  lista.splice(posicao + 1, 0, adiantada);
  return lista;
})();

export const MOTIVO_PADRAO = 'Atraso no fornecimento de insumos e condições climáticas adversas';
export const MOTIVO_ATRASO = 'Fornecedor atrasou a entrega das grelhas articuladas';
export const DIAS_ATRASO = 7;

export const ATRASOS_REGISTRADOS = { [ETAPA_ATRASADA_ID]: { dias: DIAS_ATRASO, motivo: MOTIVO_ATRASO } };
export const ADIANTAMENTOS = { [ETAPA_ADIANTADA_ID]: { porEtapaId: ETAPA_ATRASADA_ID } };
export const SEM_ATRASOS: Record<string, { dias: number; motivo: string }> = {};
export const SEM_ADIANTAMENTOS: Record<string, { porEtapaId: string }> = {};

export const RESULTADO_ANALISE: AnaliseAtrasoResult = {
  etapaAtrasadaId: ETAPA_ATRASADA_ID,
  etapaAtrasadaCodigo: '4.1.3',
  etapaAtrasadaNome: servico('4.1.3').nome,
  motivo: MOTIVO_ATRASO,
  diasAtraso: DIAS_ATRASO,
  mensagem:
    'As bocas de lobo dependem das grelhas e não têm substituta imediata. Há duas frentes livres, fora da rede de galerias, que absorvem a equipe parada sem criar conflito de dependência.',
  sugestoes: [
    {
      etapaId: ETAPA_ADIANTADA_ID,
      codigoEap: '6.1.1',
      nome: servico('6.1.1').nome,
      justificativa:
        'Os muros de arrimo já estão concluídos e o chapisco não depende da drenagem. Usa a mesma equipe de pedreiros e mantém a frente produtiva até as grelhas chegarem.',
    },
    {
      etapaId: etapaId('9.1.1'),
      codigoEap: '9.1.1',
      nome: servico('9.1.1').nome,
      justificativa: 'O talude norte está liberado e não há predecessoras pendentes. Pode correr em paralelo sem interferir nas valas abertas.',
    },
  ],
};
