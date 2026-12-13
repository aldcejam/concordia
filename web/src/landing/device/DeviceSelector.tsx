import React from 'react';
import { cn } from '@/utils/cn';
import { DEVICE_ORDER, DEVICES } from './devices';
import { useDevice } from './DeviceContext';

export interface DeviceSelectorProps {
  tone?: 'light' | 'dark';
  size?: 'md' | 'lg';
  /** Coluna só de ícones, para a doca lateral da demonstração. */
  vertical?: boolean;
  className?: string;
}

/** Controle segmentado para escolher em qual aparelho a demonstração roda. */
export const DeviceSelector: React.FC<DeviceSelectorProps> = ({ tone = 'light', size = 'md', vertical = false, className }) => {
  const { device, setDevice } = useDevice();

  return (
    <div
      role="group"
      aria-label="Dispositivo da demonstração"
      className={cn(
        'inline-flex items-center gap-1 rounded-full border p-1',
        vertical && 'flex-col',
        tone === 'light' ? 'border-border bg-card shadow-sm' : 'border-white/15 bg-white/10',
        className,
      )}
    >
      {DEVICE_ORDER.map((id) => {
        const spec = DEVICES[id];
        const Icon = spec.icon;
        const active = id === device;
        return (
          <button
            key={id}
            type="button"
            aria-pressed={active}
            onClick={() => setDevice(id)}
            title={vertical ? spec.label : undefined}
            className={cn(
              'inline-flex items-center gap-2 rounded-full font-bold transition-all duration-fast focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
              vertical ? 'size-9 justify-center' : size === 'lg' ? 'h-11 px-4 text-sm' : 'h-9 px-3 text-xs',
              active
                ? 'border border-primary-deep bg-primary text-primary-foreground shadow-tactile'
                : tone === 'light'
                  ? 'text-muted-foreground hover:bg-muted hover:text-foreground'
                  : 'text-white/75 hover:bg-white/10 hover:text-white',
            )}
          >
            <Icon className={size === 'lg' ? 'size-4' : 'size-3.5'} aria-hidden />
            <span className={vertical ? 'sr-only' : undefined}>{spec.label}</span>
          </button>
        );
      })}
    </div>
  );
};
