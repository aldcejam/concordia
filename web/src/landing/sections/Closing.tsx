import React from 'react';
import { FileUp, HardHat, RotateCcw } from 'lucide-react';
import { ActionLink, APP_URL, scrollToChapter } from './links';

export const Closing: React.FC = () => (
  <>
    <section className="landing-dark-grid bg-primary-deep text-white">
      <div className="mx-auto max-w-[1500px] px-4 py-20 sm:px-6 lg:px-8 lg:py-28">
        <h2 className="max-w-[18ch] text-4xl font-extrabold leading-[1.05] tracking-[-0.03em] sm:text-6xl">Comece pela planilha que você já tem.</h2>
        <p className="mt-5 max-w-[52ch] text-lg leading-relaxed text-white/75">
          Importe o orçamento da obra e, em seguida, amarre as dependências. A trilha aparece pronta para a equipe acompanhar.
        </p>
        <div className="mt-9 flex flex-wrap gap-3">
          <ActionLink href={`${APP_URL.replace(/\/$/, '')}/obras/nova`} icon={<FileUp className="size-4" aria-hidden />}>
            Importar orçamento
          </ActionLink>
          <button
            type="button"
            onClick={() => scrollToChapter(0)}
            className="inline-flex h-12 items-center gap-2 rounded-md border border-white/25 bg-white/10 px-6 text-base font-bold text-white transition-colors duration-fast hover:bg-white/20 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
          >
            <RotateCcw className="size-4" aria-hidden />
            Rever a demonstração
          </button>
        </div>
        <p className="mt-16 max-w-[70ch] border-t border-dashed border-white/20 pt-6 text-sm leading-relaxed text-white/60">
          O Concordia roda sobre o{' '}
          <a href="./framework.html" className="font-bold text-white underline decoration-white/40 underline-offset-4 hover:decoration-white focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white">
            Chronos, um framework de cronogramas
          </a>
          . A mesma base atende obras civis, sprints de software no DevFlow e trabalhos acadêmicos no ThesisFlow.
        </p>
      </div>
    </section>
    <footer className="bg-primary-deep text-white/60">
      <div className="mx-auto flex max-w-[1500px] flex-wrap items-center gap-3 border-t border-white/10 px-4 py-6 text-sm sm:px-6 lg:px-8">
        <HardHat className="size-4 text-white" aria-hidden />
        <span className="font-extrabold text-white">Concordia</span>
        <span>Acompanhamento físico-financeiro de obras civis.</span>
        <span className="ml-auto">A obra da demonstração é fictícia.</span>
      </div>
    </footer>
  </>
);
