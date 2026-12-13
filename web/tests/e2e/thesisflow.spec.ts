import { test, expect, type Page, type Route } from '@playwright/test';

const projetoId = 'tcc-demo';

const secao = (id: string, codigo: string, titulo: string, extra: object = {}) => ({
  id,
  codigo,
  titulo,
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
  peso: 25,
  bloqueada: false,
  bloqueadaPor: [],
  ...extra,
});

function secoesIniciais() {
  return [
    secao('s-11', 'SEC-1.1', 'Fundamentação teórica', { natureza: 'FUNDAMENTACAO', quantidadeExecutada: 10, paginasValidadas: 10, percentualAtual: 100 }),
    secao('s-12', 'SEC-1.2', 'Revisão sistemática', { natureza: 'SLR', quantidadeExecutada: 8, paginasValidadas: 4, percentualAtual: 40 }),
    secao('s-21', 'SEC-2.1', 'Aprovação no comitê de ética', {
      tipo: 'EMPIRICA',
      natureza: 'COLETA_CAMPO',
      idBloco: 'cap-2',
      metaQuantidade: 1,
      unidadeMedida: 'PARECER',
      medidaEmPaginas: false,
      requerComiteEtica: true,
    }),
    secao('s-22', 'SEC-2.2', 'Aplicação do questionário', {
      tipo: 'EMPIRICA',
      natureza: 'COLETA_CAMPO',
      idBloco: 'cap-2',
      metaQuantidade: 50,
      unidadeMedida: 'RESPOSTAS',
      medidaEmPaginas: false,
      bloqueada: true,
      bloqueadaPor: ['SEC-2.1'],
    }),
    secao('s-31', 'SEC-3.1', 'ABNT e BibTeX', { tipo: 'FORMATACAO', natureza: 'ABNT_BIBTEX', idBloco: 'cap-3' }),
  ];
}

const projeto = {
  id: projetoId,
  titulo: 'Avaliação empírica de frameworks',
  status: 'EM_ANDAMENTO',
  autor: 'Marina Souza',
  orientador: 'Prof. Uirá Kulesza',
  programa: 'PPgSC',
  totalSecoes: 5,
  totalMetaPaginas: 30,
  totalPaginasValidadas: 14,
  progresso: 35,
};

const blocos = [
  { id: 'cap-1', codigo: 'CAP-1', nome: 'Fundamentação', ementa: 'Base conceitual', progressoConsolidado: 70 },
  { id: 'cap-2', codigo: 'CAP-2', nome: 'Pesquisa empírica', ementa: null, progressoConsolidado: 0 },
  { id: 'cap-3', codigo: 'CAP-3', nome: 'Normalização', ementa: null, progressoConsolidado: 0 },
];

interface Estado {
  secoes: ReturnType<typeof secoesIniciais>;
  apontamentos: Record<string, unknown>[];
  validacoes: Record<string, unknown>[];
  analises: Record<string, unknown>[];
  adiantamentos: Record<string, unknown>[];
  importacoesMarkdown: Record<string, unknown>[];
  importacoesJson: Record<string, unknown>[];
  dependencias: Record<string, unknown>[];
  projetos: object[];
}

const json = (route: Route, status: number, body: unknown) =>
  route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) });

async function setupApi(page: Page, parcial: Partial<Estado> = {}): Promise<Estado> {
  const estado: Estado = {
    secoes: secoesIniciais(),
    apontamentos: [],
    validacoes: [],
    analises: [],
    adiantamentos: [],
    importacoesMarkdown: [],
    importacoesJson: [],
    dependencias: [],
    projetos: [projeto],
    ...parcial,
  };
  await page.addInitScript(() => {
    document.addEventListener(
      'DOMContentLoaded',
      () => {
        const style = document.createElement('style');
        style.textContent = 'ds-overlay { display: none !important; }';
        document.head.append(style);
      },
      { once: true },
    );
  });

  await page.route(
    (url) => url.pathname.startsWith('/api/thesisflow/'),
    async (route) => {
      const request = route.request();
      const path = new URL(request.url()).pathname;
      const metodo = request.method();
      const base = '/api/thesisflow/projetos';

      if (path === base && metodo === 'GET') return json(route, 200, estado.projetos);
      if (path === `${base}/importacoes/markdown` && metodo === 'POST') {
        estado.importacoesMarkdown.push(request.postDataJSON());
        return json(route, 201, { projetoId, titulo: projeto.titulo, blocos: 1, secoes: 1, dependencias: 0 });
      }
      if (path === `${base}/importacoes/json` && metodo === 'POST') {
        estado.importacoesJson.push(request.postDataJSON());
        return json(route, 201, { projetoId, titulo: projeto.titulo, blocos: 1, secoes: 1, dependencias: 0 });
      }
      if (path === `${base}/${projetoId}` && metodo === 'GET') return json(route, 200, projeto);
      if (path === `${base}/${projetoId}/blocos`) return json(route, 200, blocos);
      if (path === `${base}/${projetoId}/capitulos` && metodo === 'GET') return json(route, 200, estado.secoes);
      if (path === `${base}/${projetoId}/dependencias` && metodo === 'GET') {
        return json(route, 200, [
          { id: 'd-1', idPredecessora: 's-21', predecessora: 'SEC-2.1', idSucessora: 's-22', sucessora: 'SEC-2.2', tipo: 'FI', obrigatoria: true },
          ...estado.dependencias,
        ]);
      }
      if (path === `${base}/${projetoId}/dependencias` && metodo === 'POST') {
        const corpo = request.postDataJSON();
        const nome = (id: string) => estado.secoes.find((s) => s.id === id)?.codigo;
        const criada = { id: `d-${estado.dependencias.length + 2}`, ...corpo, predecessora: nome(corpo.idPredecessora), sucessora: nome(corpo.idSucessora) };
        estado.dependencias.push(criada);
        return json(route, 201, criada);
      }

      const apontamento = path.match(new RegExp(`^${base}/${projetoId}/capitulos/([^/]+)/apontamentos$`));
      if (apontamento && metodo === 'POST') {
        const corpo = request.postDataJSON();
        estado.apontamentos.push({ secaoId: apontamento[1], ...corpo });
        estado.secoes = estado.secoes.map((s) => (s.id === apontamento[1] ? { ...s, quantidadeExecutada: corpo.quantidadeExecutada } : s));
        return json(route, 200, estado.secoes.find((s) => s.id === apontamento[1]));
      }

      const validacao = path.match(new RegExp(`^${base}/${projetoId}/capitulos/([^/]+)/validacao$`));
      if (validacao && metodo === 'PATCH') {
        const corpo = request.postDataJSON();
        estado.validacoes.push({ secaoId: validacao[1], ...corpo });
        const alvo = estado.secoes.find((s) => s.id === validacao[1])!;
        if (corpo.paginasValidadas > alvo.quantidadeExecutada) {
          return json(route, 400, {
            title: 'Requisição inválida',
            status: 400,
            detail: `O orientador não pode validar ${corpo.paginasValidadas} páginas em ${alvo.codigo}: só ${alvo.quantidadeExecutada} foram escritas.`,
          });
        }
        estado.secoes = estado.secoes.map((s) =>
          s.id === validacao[1]
            ? { ...s, paginasValidadas: corpo.paginasValidadas, percentualAtual: Math.min(100, (corpo.paginasValidadas / s.metaQuantidade) * 100) }
            : s,
        );
        return json(route, 200, estado.secoes.find((s) => s.id === validacao[1]));
      }

      if (path === `${base}/${projetoId}/analise-atraso` && metodo === 'POST') {
        const corpo = request.postDataJSON();
        estado.analises.push(corpo);
        return json(route, 200, {
          capituloAtrasadoId: 's-21',
          capituloAtrasadoCodigo: 'SEC-2.1',
          capituloAtrasadoTitulo: 'Aprovação no comitê de ética',
          motivo: corpo.motivo,
          diasAtraso: corpo.diasAtraso,
          parecer: 'Atraso no comitê de ética em SEC-2.1: 1 frente(s) teórica(s) sem dependência dela.',
          sugestoes: [{ capituloId: 's-31', codigo: 'SEC-3.1', titulo: 'ABNT e BibTeX', justificativa: 'Frente de ABNT/BibTeX livre.' }],
        });
      }

      if (path === `${base}/${projetoId}/aplicar-adiantamento` && metodo === 'POST') {
        estado.adiantamentos.push(request.postDataJSON());
        return json(route, 200, estado.secoes);
      }
      return route.continue();
    },
  );
  return estado;
}

test('ThesisFlow: abre o trabalho, aponta páginas, o orientador valida e o percentual sobe', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Trabalhos acadêmicos' })).toBeVisible();
  await page.getByRole('button', { name: /Avaliação empírica de frameworks/ }).click();

  await expect(page).toHaveURL(new RegExp(`/projetos/${projetoId}$`));
  await expect(page.getByRole('region', { name: 'Bloco CAP-1: Fundamentação' })).toBeVisible();
  await expect(page.locator('[data-secao-id="s-11"]')).toHaveAttribute('data-estado', 'completed');
  await expect(page.locator('[data-secao-id="s-12"]')).toHaveAttribute('data-estado', 'in_progress');
  await expect(page.locator('[data-secao-id="s-22"]')).toHaveAttribute('data-estado', 'locked');

  await page.locator('[data-secao-id="s-12"] button').click();
  const drawer = page.getByRole('dialog');
  await expect(drawer.getByRole('heading', { name: 'Revisão sistemática' })).toBeVisible();

  await drawer.getByLabel(/Total de páginas escritas/).fill('10');
  await drawer.getByRole('button', { name: 'Salvar apontamento' }).click();
  await expect(drawer.getByText('Apontamento salvo: 10 páginas no total.')).toBeVisible();
  expect(estado.apontamentos.at(-1)).toMatchObject({ secaoId: 's-12', quantidadeExecutada: 10 });
  await expect(drawer.getByRole('progressbar', { name: /Páginas escritas: 10 de 10/ })).toBeVisible();

  const validacao = drawer.getByRole('form', { name: 'Validação do orientador' });
  await validacao.getByLabel(/Total de páginas validadas/).fill('9');
  await validacao.getByRole('button', { name: 'Registrar validação' }).click();
  await expect(validacao.getByText('Validação registrada: 9 de 10 páginas.')).toBeVisible();
  expect(estado.validacoes.at(-1)).toEqual({ secaoId: 's-12', paginasValidadas: 9 });
  await expect(drawer.getByLabel('Percentual atual 90%')).toBeVisible();
});

test('ThesisFlow: atraso no comitê sugere frente teórica e aplica o adiantamento', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto(`/projetos/${projetoId}`);

  await page.locator('[data-secao-id="s-21"] button').click();
  const drawer = page.getByRole('dialog');
  await expect(drawer.getByText('Aprovação do comitê de ética (CEP)')).toBeVisible();
  await expect(drawer.getByRole('form', { name: 'Validação do orientador' })).toHaveCount(0);
  await drawer.getByRole('button', { name: 'Reportar atraso' }).click();

  const modal = page.getByRole('dialog', { name: /Reprogramação do trabalho/ });
  await modal.getByLabel('Motivo do Atraso').fill('O CEP adiou a reunião');
  await modal.getByLabel('Dias Estimados de Atraso').fill('20');
  await modal.getByRole('button', { name: /Buscar opções de adiantamento/ }).click();
  await expect(modal.getByText(/Atraso no comitê de ética em SEC-2.1/)).toBeVisible();
  expect(estado.analises.at(-1)).toEqual({ capituloId: 's-21', motivo: 'O CEP adiou a reunião', diasAtraso: 20 });

  await modal.getByRole('button', { name: /Adiantar esta seção/ }).click();
  await expect(page.getByText(/SEC-3.1 foi adiantada para logo após SEC-2.1/)).toBeVisible();
  expect(estado.adiantamentos.at(-1)).toEqual({ capituloAtrasadoId: 's-21', capituloAdiantadoId: 's-31' });
  await expect(page.locator('[data-secao-id="s-31"]')).toHaveAttribute('data-estado', 'accelerate');
});

test('ThesisFlow: importa o sumário em Markdown e navega para o trabalho criado', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto('/novo');

  const editor = page.getByLabel('Ou cole o sumário em Markdown');
  await editor.fill('## [CAP-1] Intro\n### [SEC-1.1] Contexto | tipo=TEXTUAL');
  await expect(page.getByRole('alert')).toContainText('meta=');
  await expect(page.getByRole('button', { name: 'Importar trabalho' })).toBeDisabled();

  const sumario = '---\ntitulo: Meu TCC\norientador: Profa. Ana\n---\n## [CAP-1] Introdução\n### [SEC-1.1] Contexto | tipo=TEXTUAL | meta=6';
  await editor.fill(sumario);
  await expect(page.getByRole('region', { name: 'Pré-visualização da estrutura' })).toContainText('Estrutura válida');
  await page.getByRole('button', { name: 'Importar trabalho' }).click();
  await expect(page).toHaveURL(new RegExp(`/projetos/${projetoId}$`));
  expect(estado.importacoesMarkdown.at(-1)).toEqual({ conteudo: sumario });
});

test('ThesisFlow: importa a estrutura em JSON', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto('/novo');

  await page.getByRole('radio', { name: 'Estrutura (JSON)' }).click();
  const estrutura = {
    titulo: 'Dissertação',
    orientador: 'Prof. Bruno',
    blocos: [{ codigo: 'CAP-1', nome: 'Introdução', secoes: [{ codigo: 'SEC-1.1', titulo: 'Motivação', meta: 5 }] }],
  };
  await page.getByLabel('Ou cole o JSON da estrutura').fill(JSON.stringify(estrutura));
  await page.getByRole('button', { name: 'Importar trabalho' }).click();
  await expect(page).toHaveURL(new RegExp(`/projetos/${projetoId}$`));
  expect(estado.importacoesJson.at(-1)).toEqual(estrutura);
});

test('ThesisFlow: o exemplo mostra Markdown e JSON e o escolhido vai para o editor', async ({ page }) => {
  await setupApi(page);
  await page.goto('/novo');

  await page.getByRole('button', { name: 'Ver exemplo do arquivo' }).click();
  const modal = page.getByRole('dialog');
  await expect(modal.getByRole('tab', { name: 'Sumário (Markdown)' })).toHaveAttribute('aria-selected', 'true');
  await expect(modal).toContainText('### [SEC-2.1] Aprovação no comitê de ética');
  await modal.getByRole('tab', { name: 'Estrutura (JSON)' }).click();
  await expect(modal).toContainText('"orientador": "Profa. Carla Mendes"');
  await modal.getByRole('button', { name: 'Usar este exemplo' }).click();

  await expect(page.getByRole('radio', { name: 'Estrutura (JSON)' })).toHaveAttribute('aria-checked', 'true');
  const previa = page.getByRole('region', { name: 'Pré-visualização da estrutura' });
  await expect(previa).toContainText('Estrutura válida');
  await expect(previa).toContainText('Uso de aplicativos de transporte');
});

test('ThesisFlow: vincula duas seções na página de dependências', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto(`/projetos/${projetoId}/dependencias`);

  await expect(page.getByRole('heading', { name: 'Matriz de dependências (1)' })).toBeVisible();
  await page.getByLabel(/Predecessora/).selectOption('s-12');
  await page.getByLabel(/Sucessora/).selectOption('s-31');
  await page.getByRole('button', { name: 'Vincular seções' }).click();
  await expect(page.getByText('SEC-3.1 agora depende de SEC-1.2 (FI).')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Matriz de dependências (2)' })).toBeVisible();
  expect(estado.dependencias.at(-1)).toMatchObject({ idPredecessora: 's-12', idSucessora: 's-31', tipo: 'FI', obrigatoria: true });
});

test('ThesisFlow: lista vazia leva à importação', async ({ page }) => {
  await setupApi(page, { projetos: [] });
  await page.goto('/');

  await expect(page.getByText('Nenhum trabalho acadêmico ainda')).toBeVisible();
  await page.getByRole('button', { name: 'Importar primeiro trabalho' }).click();
  await expect(page).toHaveURL(/\/novo$/);
});
