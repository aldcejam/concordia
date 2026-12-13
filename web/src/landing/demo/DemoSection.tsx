import React, { useCallback, useEffect, useRef, useState } from 'react';
import { DeviceFrame } from '../device/DeviceFrame';
import { DeviceSelector } from '../device/DeviceSelector';
import { DEVICES } from '../device/devices';
import { useDevice } from '../device/DeviceContext';
import { readProgress, scrollPosition, scrollToProgress, useScrollProgress } from '../lib/scrollProgress';
import { ChapterRail } from './ChapterRail';
import { CHAPTERS } from './chapters';
import { clamp01 } from '../lib/motion';
import { activeStepIndex, locate, scrollAt, timeAt, TOTAL_SCROLL_VH, TOTAL_SECONDS } from './timeline';
import { ChapterCard } from './ChapterCard';
import { DemoCursor } from './DemoCursor';
import { Scrubber } from './Scrubber';
import { useDirector } from './useDirector';
import { useTitleMagnet } from './useTitleMagnet';

/** No play, a cartela de transição passa este tanto de vezes mais rápido que o roteiro (3,5 s viram ~1,2 s). */
const CARD_PLAY_RATE = 3;

/**
 * Reprodução automática: avança o tempo do roteiro em tempo real e rola a página até o ponto equivalente,
 * até o fim ou até a pessoa mexer na rolagem. Anda no tempo, e não na rolagem, para que a cartela dure
 * os seus segundos e não a rolagem extra que ela tem.
 */
function usePlayer(sectionRef: React.RefObject<HTMLElement>, playing: boolean, setPlaying: (value: boolean) => void) {
  useEffect(() => {
    const section = sectionRef.current;
    if (!playing || !section) return;
    const startAt = readProgress(section);
    const from = startAt >= 0.995 || startAt <= 0 ? 0 : timeAt(startAt);
    window.scrollTo(0, scrollPosition(section, scrollAt(from)));

    // Soma o tempo real entre quadros, sem teto: com a página pesada e poucos quadros por segundo, o play não atrasa.
    // Nas cartelas de transição ele anda CARD_PLAY_RATE vezes mais rápido.
    let time = from;
    let last = performance.now();
    let frame = 0;
    const stop = () => setPlaying(false);
    const step = (now: number) => {
      const rate = locate(time).card === null ? 1 : CARD_PLAY_RATE;
      time = clamp01(time + (rate * Math.min(1, (now - last) / 1000)) / TOTAL_SECONDS);
      last = now;
      window.scrollTo(0, scrollPosition(section, scrollAt(time)));
      if (time >= 1) stop();
      else frame = requestAnimationFrame(step);
    };
    frame = requestAnimationFrame(step);
    window.addEventListener('wheel', stop, { passive: true });
    window.addEventListener('touchstart', stop, { passive: true });
    window.addEventListener('keydown', stop);
    return () => {
      cancelAnimationFrame(frame);
      window.removeEventListener('wheel', stop);
      window.removeEventListener('touchstart', stop);
      window.removeEventListener('keydown', stop);
    };
  }, [playing, sectionRef, setPlaying]);
}

export const DemoSection: React.FC = () => {
  const sectionRef = useRef<HTMLElement>(null);
  const cursorRef = useRef<HTMLDivElement>(null);
  // A rolagem suavizada vira tempo do roteiro; nas transições, muita rolagem vale pouco tempo.
  const scrolled = useScrollProgress(sectionRef);
  const p = timeAt(scrolled);
  const { device } = useDevice();
  const spec = DEVICES[device];
  const { index, local, screenIndex, screenLocal, card } = locate(p);
  const chapter = CHAPTERS[index];
  // Durante a entrada da cartela a tela ainda é a do capítulo anterior, parada no fim.
  const screenChapter = CHAPTERS[screenIndex];
  const step = chapter.steps[activeStepIndex(chapter, local)];

  const [doc, setDoc] = useState<Document | null>(null);
  const [playing, setPlaying] = useState(false);
  /** Até quando o ímã do título ignora a rolagem (saltos feitos pela própria página). */
  const magnetQuietUntil = useRef(0);

  useDirector({ doc, plan: screenChapter.cursor, scroll: screenChapter.scroll, p: screenLocal, device, paused: false }, cursorRef);
  usePlayer(sectionRef, playing, setPlaying);
  useTitleMagnet(sectionRef, !playing, magnetQuietUntil);

  const seek = useCallback((globalP: number, smooth = true) => {
    setPlaying(false);
    magnetQuietUntil.current = performance.now() + (smooth ? 1500 : 400);
    if (sectionRef.current) scrollToProgress(sectionRef.current, scrollAt(globalP), smooth ? 'smooth' : 'auto');
  }, []);

  return (
    <section
      id="demo"
      ref={sectionRef}
      aria-label="Demonstração do Concordia"
      className="relative bg-muted blueprint-grid"
      style={{ height: `calc(${TOTAL_SCROLL_VH}vh + 100svh)` }}
    >
      <div className="sticky top-16 h-[calc(100svh-4rem)]">
        <div className="mx-auto grid h-full max-w-[1500px] grid-cols-[minmax(0,1fr)] gap-6 px-3 py-3 sm:px-6 lg:grid-cols-[minmax(300px,360px)_minmax(0,1fr)] lg:gap-10 lg:px-8 lg:py-5">
          <ChapterRail index={index} local={local} onSeek={seek} className="hidden lg:flex" />

          <div className="flex min-h-0 gap-3 sm:gap-5">
            <div className="flex min-h-0 min-w-0 flex-1 flex-col gap-3">
              <DeviceFrame
                spec={spec}
                path={screenChapter.path}
                interactive={false}
                onDocument={setDoc}
                overlay={card !== null ? <ChapterCard index={index} offset={card} screenWidth={spec.width} /> : null}
              >
                <React.Fragment key={screenChapter.screen}>{screenChapter.render(screenLocal)}</React.Fragment>
                <DemoCursor
                  key={`${spec.pointer}-${screenChapter.dragLabel ?? ''}`}
                  ref={cursorRef}
                  pointer={spec.pointer}
                  dragLabel={screenChapter.dragLabel}
                />
              </DeviceFrame>

              {/* Legenda para telas sem o trilho lateral, que nelas é o único lugar com o capítulo e o passo. */}
              <div className="min-h-[3.25rem] lg:hidden" aria-live="polite">
                <p className="text-sm font-extrabold text-foreground">
                  {chapter.title}
                  <span className="font-mono text-[11px] font-semibold text-muted-foreground"> {chapter.uc}</span>
                </p>
                <p className="text-sm leading-snug text-muted-foreground">
                  <span className="font-bold text-foreground">{step.title}.</span> {step.text}
                </p>
              </div>
            </div>

            {/* Doca: aparelho, play e linha do tempo numa coluna estreita, para a tela ficar com quase todo o espaço. */}
            <aside
              aria-label="Controles da demonstração"
              className="flex w-14 shrink-0 flex-col items-center gap-4 rounded-full border border-border bg-card/95 py-2 shadow-sm backdrop-blur"
            >
              <DeviceSelector vertical className="border-0 bg-transparent p-0 shadow-none" />
              <span aria-hidden className="h-px w-6 bg-border" />
              <Scrubber className="flex-1 pb-2" p={p} index={index} playing={playing} onTogglePlay={() => setPlaying((value) => !value)} onSeek={seek} />
            </aside>
          </div>
        </div>
      </div>
    </section>
  );
};
