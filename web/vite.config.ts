import { defineConfig, loadEnv, type Plugin } from 'vite';
import react from '@vitejs/plugin-react';
import { domscribe } from '@domscribe/react/vite';
import path from 'path';
import { IDENTIDADES, resolverAplicacao, type IdentidadeAplicacao } from './src/aplicacoes/identidades';

function identidadeHtml(identidade: IdentidadeAplicacao): Plugin {
  return {
    name: 'chronos-identidade-html',
    transformIndexHtml: (html) =>
      html
        .replace(/<title>.*<\/title>/, `<title>${identidade.titulo}</title>`)
        .replace('%CHRONOS_FAVICON%', identidade.favicon),
  };
}

export default defineConfig(({ mode }) => {
  const env: Record<string, string> = loadEnv(mode, __dirname, '');
  const aplicacao = resolverAplicacao(env.VITE_CHRONOS_APLICACAO);
  const identidade = IDENTIDADES[aplicacao];

  return {
    cacheDir: `node_modules/.vite-${aplicacao}`,
    plugins: [
      react(),
      identidadeHtml(identidade),
      domscribe({
        relay: {
          autoStart: true,
          host: '127.0.0.1',
        },
        overlay: {
          initialMode: 'expanded',
        },
      }),
    ],
    resolve: {
      alias: {
        '@': path.resolve(__dirname, './src'),
      },
    },
    server: {
      port: identidade.portaDev,
      proxy: {
        '/api': {
          target: env.VITE_API_TARGET || identidade.apiLocal,
          changeOrigin: true,
        },
      },
    },
    preview: {
      port: identidade.portaDev - 1000,
    },
  };
});
