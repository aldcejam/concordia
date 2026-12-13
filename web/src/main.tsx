import React, { lazy, Suspense, type ComponentType } from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { APLICACAO_ATUAL } from './aplicacoes/aplicacaoAtual';
import type { AplicacaoChronos } from './aplicacoes/identidades';
import './styles.css';

const ROTEADORES: Record<AplicacaoChronos, () => Promise<{ default: ComponentType }>> = {
  concordia: () => import('./router'),
  devflow: () => import('./devflow/router'),
  thesisflow: () => import('./thesisflow/router'),
};

const Roteador = lazy(ROTEADORES[APLICACAO_ATUAL]);

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      retry: 1,
      staleTime: 1000 * 60 * 5, // 5 minutos
    },
  },
});

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Suspense fallback={null}>
          <Roteador />
        </Suspense>
      </BrowserRouter>
    </QueryClientProvider>
  </React.StrictMode>,
);
