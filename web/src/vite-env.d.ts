/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_CHRONOS_APLICACAO?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
