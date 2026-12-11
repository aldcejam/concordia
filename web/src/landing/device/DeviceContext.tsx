import React, { createContext, useContext, useMemo, useState } from 'react';
import type { DeviceId } from './devices';

interface DeviceContextValue {
  device: DeviceId;
  setDevice: (device: DeviceId) => void;
}

const DeviceContext = createContext<DeviceContextValue | null>(null);

const initialDevice = (): DeviceId =>
  typeof window !== 'undefined' && window.matchMedia('(max-width: 767px)').matches ? 'phone' : 'desktop';

export const DeviceProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [device, setDevice] = useState<DeviceId>(initialDevice);
  const value = useMemo(() => ({ device, setDevice }), [device]);
  return <DeviceContext.Provider value={value}>{children}</DeviceContext.Provider>;
};

// eslint-disable-next-line react-refresh/only-export-components
export function useDevice(): DeviceContextValue {
  const context = useContext(DeviceContext);
  if (!context) throw new Error('useDevice precisa estar dentro de <DeviceProvider>.');
  return context;
}
