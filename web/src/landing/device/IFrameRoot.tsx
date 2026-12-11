import React, { useCallback, useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';

const SRC_DOC = `<!DOCTYPE html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><style>html{scrollbar-width:none}html::-webkit-scrollbar{display:none}</style></head><body class="font-sans antialiased"></body></html>`;

const CLONE_ATTR = 'data-landing-style';

/** Replica no iframe as folhas de estilo da página (tokens, Tailwind, fontes); no dev, acompanha o HMR. */
function syncStyles(target: Document) {
  target.head.querySelectorAll(`[${CLONE_ATTR}]`).forEach((node) => node.remove());
  document.head.querySelectorAll('style, link[rel="stylesheet"]').forEach((node) => {
    const clone = node.cloneNode(true) as HTMLElement;
    clone.setAttribute(CLONE_ATTR, '');
    target.head.appendChild(clone);
  });
}

export interface IFrameRootProps {
  width: number;
  height: number;
  title: string;
  /** Quando falso, o iframe some da árvore de acessibilidade e do foco (modo "assistir"). */
  interactive: boolean;
  onDocument: (doc: Document | null) => void;
  children: React.ReactNode;
}

/**
 * Renderiza os filhos dentro de um iframe com a viewport do aparelho escolhido. Por ser uma viewport de verdade,
 * os breakpoints (sm, lg) dos componentes reais reagem à largura do aparelho e não à da janela do navegador.
 */
export const IFrameRoot: React.FC<IFrameRootProps> = ({ width, height, title, interactive, onDocument, children }) => {
  const iframeRef = useRef<HTMLIFrameElement>(null);
  const observerRef = useRef<MutationObserver | null>(null);
  const [body, setBody] = useState<HTMLElement | null>(null);

  const handleLoad = useCallback(() => {
    const doc = iframeRef.current?.contentDocument;
    if (!doc?.body) return;
    syncStyles(doc);
    observerRef.current?.disconnect();
    observerRef.current = new MutationObserver(() => syncStyles(doc));
    observerRef.current.observe(document.head, { childList: true, subtree: true, characterData: true });
    setBody(doc.body);
    onDocument(doc);
  }, [onDocument]);

  useEffect(
    () => () => {
      observerRef.current?.disconnect();
      onDocument(null);
    },
    [onDocument],
  );

  return (
    <>
      <iframe
        ref={iframeRef}
        title={title}
        srcDoc={SRC_DOC}
        onLoad={handleLoad}
        width={width}
        height={height}
        tabIndex={interactive ? 0 : -1}
        aria-hidden={interactive ? undefined : true}
        className="block border-0 bg-background"
        style={{ width, height }}
      />
      {body && createPortal(children, body)}
    </>
  );
};
