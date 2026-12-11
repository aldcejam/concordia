import React, { useLayoutEffect, useRef, useState } from 'react';

import type { PuppetAction } from './puppetActions';

/**
 * Reproduz as ações, uma por commit, antes da pintura (atualizações em layout effect são síncronas).
 * Monte-o com a mesma `key` dos componentes que ele opera: ao mudar de fase, tudo remonta e a sequência
 * é refeita do zero, então rolar para trás ou para frente sempre chega ao mesmo estado.
 */
export const Puppet: React.FC<{ actions: PuppetAction[] }> = ({ actions }) => {
  const anchorRef = useRef<HTMLSpanElement>(null);
  const actionsRef = useRef(actions);
  actionsRef.current = actions;
  const [step, setStep] = useState(0);

  useLayoutEffect(() => {
    const doc = anchorRef.current?.ownerDocument;
    const list = actionsRef.current;
    if (!doc || step >= list.length) return;
    list[step](doc);
    setStep(step + 1);
  }, [step]);

  return <span ref={anchorRef} hidden />;
};
