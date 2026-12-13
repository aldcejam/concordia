import { test, expect, type Page, type Route } from '@playwright/test';

const projetoId = 'proj-demo';

const item = (id: string, chave: string, titulo: string, extra: object = {}) => ({
  id,
  chave,
  titulo,
  tipo: 'HISTORIA',
  idEpico: 'ep-auth',
  storyPoints: 5,
  valorNegocio: 8,
  squad: 'Squad Alfa',
  branch: null,
  horasEstimadas: 12,
  horasConsumidas: 0,
  criteriosAtendidos: false,
  percentualAtual: 0,
  peso: 0.25,
  bloqueada: false,
  bloqueadaPor: [],
  ...extra,
});

function itensIniciais() {
  return [
    item('it-1', 'PA-101', 'Tela de login', { horasConsumidas: 12, criteriosAtendidos: true, percentualAtual: 100 }),
    item('it-2', 'PA-102', 'Recuperação de senha', { horasConsumidas: 6, percentualAtual: 50, branch: 'feature/PA-102' }),
    item('it-3', 'PA-103', 'Autenticação em dois fatores', { bloqueada: true, bloqueadaPor: ['PA-102'] }),
    item('it-4', 'PA-201', 'Cobrança recorrente', { idEpico: 'ep-pag', tipo: 'TAREFA' }),
  ];
}

const projeto = {
  id: projetoId,
  descricao: 'Portal de Autoatendimento',
  status: 'EM_ANDAMENTO',
  velocityPontos: 34,
  repositorio: 'github.com/acme/portal',
  totalStoryPoints: 20,
  progresso: 25,
};

const epicos = [
  { id: 'ep-auth', chave: 'EP-1', nome: 'Autenticação e acesso', objetivo: 'Login seguro', progressoConsolidado: 50 },
  { id: 'ep-pag', chave: 'EP-2', nome: 'Pagamentos', objetivo: 'Cobrança', progressoConsolidado: 0 },
];

interface Estado {
  itens: ReturnType<typeof itensIniciais>;
  apontamentos: Record<string, unknown>[];
  analises: Record<string, unknown>[];
  adiantamentos: Record<string, unknown>[];
  importacoes: Record<string, unknown>[];
  projetos: object[];
  falharApontamento: boolean;
}

const json = (route: Route, status: number, body: unknown) =>
  route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) });

async function setupApi(page: Page, parcial: Partial<Estado> = {}): Promise<Estado> {
  const estado: Estado = {
    itens: itensIniciais(),
    apontamentos: [],
    analises: [],
    adiantamentos: [],
    importacoes: [],
    projetos: [projeto],
    falharApontamento: false,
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
    (url) => url.pathname.startsWith('/api/devflow/'),
    async (route) => {
      const request = route.request();
      const path = new URL(request.url()).pathname;
      const metodo = request.method();
      const base = '/api/devflow/projetos';

      if (path === base && metodo === 'GET') return json(route, 200, estado.projetos);
      if (path === `${base}/importacoes` && metodo === 'POST') {
        const corpo = request.postDataJSON();
        estado.importacoes.push(corpo);
        return json(route, 201, { projetoId, descricao: corpo.nome, epicos: 1, itens: 1, dependencias: 0 });
      }
      if (path === `${base}/${projetoId}` && metodo === 'GET') return json(route, 200, projeto);
      if (path === `${base}/${projetoId}/epicos`) return json(route, 200, epicos);
      if (path === `${base}/${projetoId}/itens` && metodo === 'GET') return json(route, 200, estado.itens);
      if (path === `${base}/${projetoId}/dependencias` && metodo === 'GET') return json(route, 200, []);

      const apontamento = path.match(new RegExp(`^${base}/${projetoId}/itens/([^/]+)/apontamentos$`));
      if (apontamento && metodo === 'POST') {
        const corpo = request.postDataJSON();
        estado.apontamentos.push({ itemId: apontamento[1], ...corpo });
        if (estado.falharApontamento) {
          return json(route, 400, { title: 'Requisição inválida', status: 400, detail: 'Horas menores que o último apontamento.' });
        }
        estado.itens = estado.itens.map((i) =>
          i.id === apontamento[1]
            ? { ...i, horasConsumidas: corpo.horasConsumidas, percentualAtual: Math.min(99, (corpo.horasConsumidas / i.horasEstimadas) * 100) }
            : i,
        );
        return json(route, 200, estado.itens.find((i) => i.id === apontamento[1]));
      }

      if (path === `${base}/${projetoId}/analise-atraso` && metodo === 'POST') {
        const corpo = request.postDataJSON();
        estado.analises.push(corpo);
        return json(route, 200, {
          itemAtrasadoId: 'it-2',
          itemAtrasadoChave: 'PA-102',
          itemAtrasadoTitulo: 'Recuperação de senha',
          motivo: corpo.motivo,
          diasAtraso: corpo.diasAtraso,
          parecer: 'Existe um item independente que pode ser antecipado.',
          sugestoes: [
            { itemId: 'it-4', chave: 'PA-201', titulo: 'Cobrança recorrente', justificativa: 'Sem predecessoras pendentes.' },
          ],
        });
      }

      if (path === `${base}/${projetoId}/aplicar-adiantamento` && metodo === 'POST') {
        estado.adiantamentos.push(request.postDataJSON());
        return json(route, 200, estado.itens);
      }
      return route.continue();
    },
  );
  return estado;
}

test('DevFlow: lista projetos, abre a trilha, aponta horas, reporta atraso e aplica a sugestão', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Projetos de software' })).toBeVisible();
  await expect(page.getByText('github.com/acme/portal').first()).toBeVisible();
  await page.getByRole('button', { name: /Portal de Autoatendimento/ }).click();

  await expect(page).toHaveURL(new RegExp(`/projetos/${projetoId}$`));
  await expect(page.getByRole('region', { name: 'Épico EP-1: Autenticação e acesso' })).toBeVisible();
  await expect(page.locator('[data-item-id="it-1"]')).toHaveAttribute('data-estado', 'completed');
  await expect(page.locator('[data-item-id="it-2"]')).toHaveAttribute('data-estado', 'in_progress');
  await expect(page.locator('[data-item-id="it-3"]')).toHaveAttribute('data-estado', 'locked');
  await expect(page.locator('[data-item-id="it-4"]')).toHaveAttribute('data-estado', 'planned');

  await page.locator('[data-item-id="it-2"] button').click();
  const drawer = page.getByRole('dialog');
  await expect(drawer.getByRole('heading', { name: 'Recuperação de senha' })).toBeVisible();
  await drawer.getByLabel(/Total de horas consumidas/).fill('9');
  await drawer.getByRole('button', { name: 'Salvar apontamento' }).click();
  await expect(drawer.getByText(/Apontamento salvo/)).toBeVisible();
  expect(estado.apontamentos.at(-1)).toMatchObject({ itemId: 'it-2', horasConsumidas: 9 });
  await expect(drawer.getByText('9h / 12h')).toBeVisible();

  await drawer.getByRole('button', { name: 'Reportar atraso' }).click();
  const modal = page.getByRole('dialog', { name: /Reprogramação do sprint/ });
  await modal.getByLabel('Motivo do Atraso').fill('Provedor de e-mail instável');
  await modal.getByLabel('Dias Estimados de Atraso').fill('2');
  await modal.getByRole('button', { name: /Buscar opções de adiantamento/ }).click();
  await expect(modal.getByText('Existe um item independente que pode ser antecipado.')).toBeVisible();
  expect(estado.analises.at(-1)).toEqual({ itemId: 'it-2', motivo: 'Provedor de e-mail instável', diasAtraso: 2 });

  await modal.getByRole('button', { name: /Adiantar este item/ }).click();
  await expect(page.getByText(/PA-201 foi adiantado para logo após PA-102/)).toBeVisible();
  expect(estado.adiantamentos.at(-1)).toEqual({ itemAtrasadoId: 'it-2', itemAdiantadoId: 'it-4' });
  await expect(page.locator('[data-item-id="it-4"]')).toHaveAttribute('data-estado', 'accelerate');
});

test('DevFlow: erro 400 no apontamento aparece no painel do item', async ({ page }) => {
  await setupApi(page, { falharApontamento: true });
  await page.goto(`/projetos/${projetoId}`);

  await page.locator('[data-item-id="it-2"] button').click();
  const drawer = page.getByRole('dialog');
  await drawer.getByLabel(/Total de horas consumidas/).fill('3');
  await drawer.getByRole('button', { name: 'Salvar apontamento' }).click();
  await expect(drawer.getByRole('alert')).toContainText('Horas menores que o último apontamento.');
});

test('DevFlow: importação valida o JSON antes de enviar e navega para o projeto criado', async ({ page }) => {
  const estado = await setupApi(page);
  await page.goto('/novo');

  const editor = page.getByLabel('Ou cole o JSON do backlog');
  await editor.fill('{ "nome": ');
  await expect(page.getByRole('alert')).toContainText('JSON inválido');
  await expect(page.getByRole('button', { name: 'Importar backlog' })).toBeDisabled();

  const backlog = {
    nome: 'Portal de Autoatendimento',
    velocityPontos: 34,
    epicos: [{ chave: 'EP-1', nome: 'Autenticação', itens: [{ chave: 'PA-101', titulo: 'Login', storyPoints: 5, horasEstimadas: 12 }] }],
  };
  await editor.fill(JSON.stringify(backlog));
  const previa = page.getByRole('region', { name: 'Pré-visualização do backlog' });
  await expect(previa).toContainText('Backlog válido');
  await expect(previa).toContainText('Épicos');

  await page.getByRole('button', { name: 'Importar backlog' }).click();
  await expect(page).toHaveURL(new RegExp(`/projetos/${projetoId}$`));
  expect(estado.importacoes.at(-1)).toEqual(backlog);
});

test('DevFlow: o exemplo do backlog abre num modal e preenche o editor', async ({ page }) => {
  await setupApi(page);
  await page.goto('/novo');

  await page.getByRole('button', { name: 'Ver exemplo do arquivo' }).click();
  const modal = page.getByRole('dialog', { name: 'Backlog (JSON)' });
  await expect(modal).toContainText('"velocityPontos": 30');
  await expect(modal).toContainText('horasEstimadas');
  await page.keyboard.press('Escape');
  await expect(modal).toHaveCount(0);

  await page.getByRole('button', { name: 'Ver exemplo do arquivo' }).click();
  await page.getByRole('button', { name: 'Usar este exemplo' }).click();
  await expect(page.getByLabel('Ou cole o JSON do backlog')).toHaveValue(/App de Agendamentos — Sprint 7/);
  await expect(page.getByRole('region', { name: 'Pré-visualização do backlog' })).toContainText('Backlog válido');
  await expect(page.getByRole('button', { name: 'Importar backlog' })).toBeEnabled();
});

test('DevFlow: lista vazia mostra o estado vazio com ação para criar projeto', async ({ page }) => {
  await setupApi(page, { projetos: [] });
  await page.goto('/');

  await expect(page.getByText('Nenhum projeto de software ainda')).toBeVisible();
  await page.getByRole('button', { name: 'Criar primeiro projeto' }).click();
  await expect(page).toHaveURL(/\/novo$/);
});
