import { Monitor, Smartphone, Tablet, type LucideIcon } from 'lucide-react';

export type DeviceId = 'desktop' | 'tablet' | 'phone';
export type PointerKind = 'mouse' | 'touch';

export interface DeviceSpec {
  id: DeviceId;
  label: string;
  /** Largura e altura da tela em px CSS: é a viewport real do iframe, então os breakpoints do Tailwind valem. */
  width: number;
  height: number;
  pointer: PointerKind;
  icon: LucideIcon;
}

export const DEVICES: Record<DeviceId, DeviceSpec> = {
  desktop: { id: 'desktop', label: 'Desktop', width: 1200, height: 750, pointer: 'mouse', icon: Monitor },
  tablet: { id: 'tablet', label: 'Tablet', width: 768, height: 1024, pointer: 'touch', icon: Tablet },
  phone: { id: 'phone', label: 'Celular', width: 390, height: 844, pointer: 'touch', icon: Smartphone },
};

export const DEVICE_ORDER: DeviceId[] = ['desktop', 'tablet', 'phone'];
