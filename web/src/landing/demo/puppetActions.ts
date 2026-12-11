/**
 * Ações sobre componentes reais que guardam estado interno (busca do EtapaPicker, filtro do EtapaNavigator,
 * realce do FileDropzone). Disparam os mesmos eventos de DOM que um usuário dispararia.
 */
export type PuppetAction = (doc: Document) => void;

function first(doc: Document, sel: string, text?: string): HTMLElement | null {
  const nodes = Array.from(doc.querySelectorAll<HTMLElement>(sel));
  return nodes.find((node) => !text || (node.textContent ?? '').includes(text)) ?? null;
}

export const typeInto =
  (sel: string, value: string): PuppetAction =>
  (doc) => {
    const input = first(doc, sel) as HTMLInputElement | null;
    if (!input) return;
    // O setter do protótipo contorna o rastreador de valor do React, como numa digitação real.
    const setter = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(input), 'value')?.set;
    setter?.call(input, value);
    input.dispatchEvent(new Event('input', { bubbles: true }));
  };

export const focusIn =
  (sel: string): PuppetAction =>
  (doc) => {
    first(doc, sel)?.dispatchEvent(new FocusEvent('focusin', { bubbles: true }));
  };

export const clickOn =
  (sel: string, text?: string): PuppetAction =>
  (doc) => {
    first(doc, sel, text)?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
  };

export const dragOver =
  (sel: string): PuppetAction =>
  (doc) => {
    const event =
      typeof DragEvent === 'function'
        ? new DragEvent('dragover', { bubbles: true, cancelable: true })
        : new Event('dragover', { bubbles: true, cancelable: true });
    first(doc, sel)?.dispatchEvent(event);
  };
