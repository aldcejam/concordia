import React from 'react';
import { cn } from '@/utils/cn';
import { CHAPTER_ENTRIES, scrollAt } from '../demo/timeline';
import { scrollToProgress } from '../lib/scrollProgress';

/** Endereço do sistema; configure VITE_CONCORDIA_APP_URL no build da landing. */
// eslint-disable-next-line react-refresh/only-export-components
export const APP_URL: string = import.meta.env.VITE_CONCORDIA_APP_URL ?? 'http://localhost:5173/';

// eslint-disable-next-line react-refresh/only-export-components
export function scrollToChapter(index: number) {
  const section = document.getElementById('demo');
  if (section) scrollToProgress(section, scrollAt(CHAPTER_ENTRIES[index] ?? 0));
}

const VARIANTS = {
  action:
    'border border-action-deep bg-action text-action-foreground shadow-action hover:-translate-y-0.5 hover:bg-action-soft active:translate-y-1 active:shadow-none',
  ghostLight: 'border border-white/25 bg-white/10 text-white hover:bg-white/20',
};

export interface ActionLinkProps extends React.AnchorHTMLAttributes<HTMLAnchorElement> {
  variant?: keyof typeof VARIANTS;
  size?: 'sm' | 'lg';
  icon?: React.ReactNode;
}

/** Link com a aparência do TactileButton, para navegação real (href) em vez de ação. */
export const ActionLink: React.FC<ActionLinkProps> = ({ variant = 'action', size = 'lg', icon, className, children, ...rest }) => (
  <a
    className={cn(
      'inline-flex select-none items-center justify-center gap-2 whitespace-nowrap rounded-md font-bold transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
      size === 'lg' ? 'h-12 px-6 text-base' : 'h-9 px-4 text-sm',
      VARIANTS[variant],
      className,
    )}
    {...rest}
  >
    {icon}
    {children}
  </a>
);
