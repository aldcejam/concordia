import { forwardRef } from 'react';
import { FileSpreadsheet } from 'lucide-react';
import type { PointerKind } from '../device/devices';

export interface DemoCursorProps {
  pointer: PointerKind;
  dragLabel?: string;
}

/**
 * Cursor (ou toque) desenhado dentro da tela simulada. A posição é aplicada direto no DOM pelo diretor a cada
 * quadro; o React só define a forma.
 */
export const DemoCursor = forwardRef<HTMLDivElement, DemoCursorProps>(({ pointer, dragLabel }, ref) => (
  <div
    ref={ref}
    aria-hidden
    style={{ position: 'fixed', left: 0, top: 0, zIndex: 2147483646, pointerEvents: 'none', opacity: 0, willChange: 'transform' }}
  >
    <span
      data-part="ripple"
      style={{
        position: 'absolute',
        left: -24,
        top: -24,
        width: 48,
        height: 48,
        borderRadius: 9999,
        border: '3px solid var(--action)',
        opacity: 0,
      }}
    />
    {pointer === 'mouse' ? (
      <svg data-part="pointer" width="26" height="30" viewBox="0 0 26 30" style={{ position: 'absolute', left: -4, top: -3, transformOrigin: '4px 3px' }}>
        <path
          d="M4 3 L4 24 L9.6 18.8 L13.4 27.4 L17.4 25.6 L13.6 17.2 L21 17.2 Z"
          fill="white"
          stroke="oklch(0.24 0.025 155)"
          strokeWidth="1.8"
          strokeLinejoin="round"
        />
      </svg>
    ) : (
      <span
        data-part="pointer"
        style={{
          position: 'absolute',
          left: -19,
          top: -19,
          width: 38,
          height: 38,
          borderRadius: 9999,
          background: 'color-mix(in oklab, var(--foreground) 22%, transparent)',
          border: '2px solid color-mix(in oklab, white 85%, transparent)',
          boxShadow: '0 4px 14px rgba(0,0,0,.18)',
        }}
      />
    )}
    {dragLabel && (
      <span
        data-part="chip"
        className="absolute left-5 top-5 hidden items-center gap-2 whitespace-nowrap rounded-xl border border-primary-deep bg-card px-3 py-2 font-mono text-xs font-bold text-foreground shadow-2xl"
      >
        <FileSpreadsheet className="size-4 text-primary" />
        {dragLabel}
      </span>
    )}
  </div>
));

DemoCursor.displayName = 'DemoCursor';
