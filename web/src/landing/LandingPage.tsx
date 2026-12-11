import React from 'react';
import { DeviceProvider } from './device/DeviceContext';
import { DemoSection } from './demo/DemoSection';
import { Closing } from './sections/Closing';
import { Hero } from './sections/Hero';
import { ResourcesSection } from './sections/ResourcesSection';
import { StatesSection } from './sections/StatesSection';
import { TopBar } from './sections/TopBar';

export const LandingPage: React.FC = () => (
  <DeviceProvider>
    <a
      href="#demo"
      className="sr-only z-popover rounded-md bg-card px-4 py-2 font-bold text-foreground focus:not-sr-only focus:fixed focus:left-4 focus:top-4"
    >
      Pular para a demonstração
    </a>
    <TopBar />
    <main>
      <Hero />
      <DemoSection />
      <StatesSection />
      <ResourcesSection />
    </main>
    <Closing />
  </DeviceProvider>
);
