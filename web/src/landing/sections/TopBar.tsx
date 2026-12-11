import React from 'react';
import { HardHat } from 'lucide-react';
import { ActionLink, APP_URL } from './links';

const NAV = [
  { href: '#demo', label: 'Demonstração' },
  { href: '#estados', label: 'Como ler a trilha' },
  { href: '#recursos', label: 'Recursos' },
];

export const TopBar: React.FC = () => (
  <header className="sticky top-0 z-header h-16 border-b border-white/10 bg-primary-deep text-white">
    <div className="mx-auto flex h-full max-w-[1500px] items-center gap-6 px-4 sm:px-6 lg:px-8">
      <a href="#inicio" className="flex items-center gap-2.5 rounded-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white">
        <span className="rounded-lg bg-white/10 p-1.5">
          <HardHat className="size-5" aria-hidden />
        </span>
        <span className="text-lg font-extrabold tracking-tight">Concordia</span>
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
      <ActionLink href={APP_URL} size="sm" className="ml-auto">
        Abrir o sistema
      </ActionLink>
    </div>
  </header>
);
