import { defineConfig } from 'orval';

const DEVFLOW_OPERATIONS: Record<string, string> = {
  'get /api/devflow/projetos': 'listarProjetos',
  'post /api/devflow/projetos': 'criarProjeto',
  'get /api/devflow/projetos/{id}': 'buscarProjetoPorId',
  'post /api/devflow/projetos/importacoes': 'importarBacklog',
  'get /api/devflow/projetos/{id}/epicos': 'listarEpicos',
  'post /api/devflow/projetos/{id}/epicos': 'criarEpico',
  'get /api/devflow/projetos/{id}/itens': 'listarItens',
  'post /api/devflow/projetos/{id}/itens': 'criarItem',
  'get /api/devflow/projetos/{id}/itens/{itemId}': 'buscarItemPorId',
  'patch /api/devflow/projetos/{id}/itens/{itemId}/criterios': 'atualizarCriterios',
  'post /api/devflow/projetos/{id}/itens/{itemId}/apontamentos': 'apontarHoras',
  'get /api/devflow/projetos/{id}/dependencias': 'listarDependenciasBacklog',
  'post /api/devflow/projetos/{id}/dependencias': 'criarDependenciaBacklog',
  'post /api/devflow/projetos/{id}/analise-atraso': 'analisarAtrasoSprint',
  'post /api/devflow/projetos/{id}/aplicar-adiantamento': 'aplicarAdiantamento',
};

const THESISFLOW_OPERATIONS: Record<string, string> = {
  'get /api/thesisflow/projetos': 'listarProjetosPesquisa',
  'post /api/thesisflow/projetos': 'criarProjetoPesquisa',
  'get /api/thesisflow/projetos/{id}': 'buscarProjetoPesquisaPorId',
  'post /api/thesisflow/projetos/importacoes/json': 'importarEstruturaTccJson',
  'post /api/thesisflow/projetos/importacoes/markdown': 'importarSumarioTccMarkdown',
  'get /api/thesisflow/projetos/{id}/blocos': 'listarBlocosPesquisa',
  'post /api/thesisflow/projetos/{id}/blocos': 'criarBlocoPesquisa',
  'get /api/thesisflow/projetos/{id}/capitulos': 'listarCapitulosPesquisa',
  'post /api/thesisflow/projetos/{id}/capitulos': 'criarCapituloPesquisa',
  'get /api/thesisflow/projetos/{id}/capitulos/{capituloId}': 'buscarCapituloPesquisaPorId',
  'patch /api/thesisflow/projetos/{id}/capitulos/{capituloId}/validacao': 'validarPaginasOrientador',
  'post /api/thesisflow/projetos/{id}/capitulos/{capituloId}/apontamentos': 'apontarAvancoCapitulo',
  'get /api/thesisflow/projetos/{id}/dependencias': 'listarDependenciasPesquisa',
  'post /api/thesisflow/projetos/{id}/dependencias': 'criarDependenciaPesquisa',
  'post /api/thesisflow/projetos/{id}/analise-atraso': 'analisarAtrasoPesquisa',
  'post /api/thesisflow/projetos/{id}/aplicar-adiantamento': 'aplicarAdiantamentoPesquisa',
};

const CONCORDIA_OPERATIONS: Record<string, string> = {
  'get /api/obras/{id}': 'buscarObraPorId',
  'post /api/obras/importacoes/pre-visualizacao': 'preVisualizarPlanilha',
  'post /api/obras/importacoes': 'importarPlanilha',
};

const nomeDaOperacao =
  (mapa: Record<string, string>) =>
  (operation: { operationId?: string }, route: string, verb: string): string => {
    const rota = route.replace(/\$\{(\w+)\}/g, '{$1}');
    return mapa[`${verb} ${rota}`] ?? operation.operationId ?? `${verb}${route}`;
  };

export default defineConfig({
  concordia: {
    input: {
      target: 'http://localhost:8080/v3/api-docs',
    },
    output: {
      target: './src/api/generated/concordia.ts',
      schemas: './src/api/generated/models',
      client: 'react-query',
      httpClient: 'fetch',
      mode: 'tags-split',
      clean: true,
      override: {
        operationName: nomeDaOperacao(CONCORDIA_OPERATIONS),
      },
    },
  },
  devflow: {
    input: {
      target: '../api/openapi.yaml',
      filters: { tags: ['DevFlow'] },
    },
    output: {
      target: './src/api/devflow/devflow.ts',
      schemas: './src/api/devflow/models',
      client: 'react-query',
      httpClient: 'fetch',
      mode: 'single',
      clean: true,
      override: {
        operationName: nomeDaOperacao(DEVFLOW_OPERATIONS),
      },
    },
  },
  thesisflow: {
    input: {
      target: '../api/openapi.yaml',
      filters: { tags: ['ThesisFlow'] },
    },
    output: {
      target: './src/api/thesisflow/thesisflow.ts',
      schemas: './src/api/thesisflow/models',
      client: 'react-query',
      httpClient: 'fetch',
      mode: 'single',
      clean: true,
      override: {
        operationName: nomeDaOperacao(THESISFLOW_OPERATIONS),
      },
    },
  },
});
