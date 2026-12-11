import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

/**
 * Landing page de apresentação do Concordia.
 *
 * Entrada própria (landing.html) para não misturar a página de apresentação com as rotas do produto:
 * sem overlay do domscribe e sem proxy da API, porque a demonstração roda inteira com dados mockados.
 */
export default defineConfig({
  plugins: [react()],
  base: './',
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5174,
    open: '/landing.html',
  },
  preview: {
    port: 4174,
    open: '/landing.html',
  },
  build: {
    outDir: 'dist-landing',
    emptyOutDir: true,
    rollupOptions: {
      input: path.resolve(__dirname, 'landing.html'),
    },
  },
});
