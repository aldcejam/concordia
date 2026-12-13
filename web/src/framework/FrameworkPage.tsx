import React, { useEffect } from 'react';
import { ArrowUp, Layers } from 'lucide-react';
import { ActionLink } from '@/landing/sections/links';
import { APPS, HOT } from './data';
import { MapSection } from './MapSection';
import { ProblemSection } from './ProblemSection';

/** Endereço da landing do Concordia, servida pelo mesmo build. */
const CONCORDIA_LANDING = './landing.html';

const NAV = [
  { href: '#problema', label: 'O problema' },
  { href: '#mapa', label: 'O mapa' },
];

const TopBar: React.FC = () => (
  <header className="sticky top-0 z-header h-16 border-b border-white/10 bg-primary-deep text-white">
    <div className="mx-auto flex h-full max-w-[1500px] items-center gap-6 px-4 sm:px-6 lg:px-8">
      <a
        href="#problema"
        className="flex items-center gap-2.5 rounded-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
      >
        <span className="rounded-lg bg-white/10 p-1.5">
          <Layers className="size-5" aria-hidden />
        </span>
        <span className="text-lg font-extrabold tracking-tight">Chronos</span>
        <span className="hidden text-sm font-semibold text-white/60 sm:inline">
          framework de cronogramas
        </span>
      </a>
      <nav aria-label="Seções" className="ml-4 hidden items-center gap-1 md:flex">
        {NAV.map((item) => (
          <a
            key={item.href}
            href={item.href}
            className="rounded-full px-3 py-2 text-sm font-semibold text-white/75 transition-colors duration-fast hover:bg-white/10 hover:text-white focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white"
          >
            {item.label}
          </a>
        ))}
      </nav>
      <ActionLink href={CONCORDIA_LANDING} variant="ghostLight" size="sm" className="ml-auto">
        Ver o Concordia
      </ActionLink>
    </div>
  </header>
);

const Closing: React.FC = () => (
  <>
    <section className="landing-dark-grid bg-primary-deep text-white">
      <div className="mx-auto max-w-[1500px] px-4 py-20 sm:px-6 lg:px-8 lg:py-28">
        <h2 className="max-w-[20ch] text-4xl font-extrabold leading-[1.05] tracking-[-0.03em] sm:text-6xl">
          Uma aplicação nova começa pelos {HOT.length} encaixes.
        </h2>
        <p className="mt-5 max-w-[56ch] text-lg leading-relaxed text-white/75">
          O item de trabalho, a regra de avanço, a recomendação e a importação. Árvore,
          dependências, medição e reprogramação já vêm prontas: o {APPS[0].name} foi a primeira
          aplicação, e o {APPS[1].name} e o {APPS[2].name} vieram depois, montados sobre o mesmo
          núcleo.
        </p>
        <div className="mt-9 flex flex-wrap gap-3">
          <ActionLink href={CONCORDIA_LANDING}>Ver o Concordia funcionando</ActionLink>
          <ActionLink
            href="#mapa"
            variant="ghostLight"
            icon={<ArrowUp className="size-4" aria-hidden />}
          >
            Voltar ao mapa
          </ActionLink>
        </div>
      </div>
    </section>
    <footer className="bg-primary-deep text-white/60">
      <div className="mx-auto flex max-w-[1500px] flex-wrap items-center gap-3 border-t border-white/10 px-4 py-6 text-sm sm:px-6 lg:px-8">
        <Layers className="size-4 text-white" aria-hidden />
        <span className="font-extrabold text-white">Chronos</span>
        <span>
          Framework de cronogramas, da disciplina DIM0138 Projeto Detalhado de Software (UFRN).
        </span>
      </div>
    </footer>
  </>
);

export const FrameworkPage: React.FC = () => {
  // A página é montada pelo React depois do carregamento, então o navegador não acha a âncora sozinho.
  useEffect(() => {
    if (window.location.hash) document.querySelector(window.location.hash)?.scrollIntoView();
  }, []);

  return (
    <>
      <a
        href="#mapa"
        className="sr-only z-popover rounded-md bg-card px-4 py-2 font-bold text-foreground focus:not-sr-only focus:fixed focus:left-4 focus:top-4"
      >
        Pular para o mapa
      </a>
      <TopBar />
      <main>
        <ProblemSection />
        <MapSection />
      </main>
      <Closing />
    </>
  );
};
