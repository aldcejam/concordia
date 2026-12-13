import { GitBranch, GraduationCap, HardHat, type LucideIcon } from 'lucide-react';
import { IDENTIDADES, resolverAplicacao, type AplicacaoChronos, type IdentidadeAplicacao } from './identidades';

export const APLICACAO_ATUAL: AplicacaoChronos = resolverAplicacao(import.meta.env?.VITE_CHRONOS_APLICACAO);

export const IDENTIDADE_ATUAL: IdentidadeAplicacao = IDENTIDADES[APLICACAO_ATUAL];

const ICONES: Record<AplicacaoChronos, LucideIcon> = {
  concordia: HardHat,
  devflow: GitBranch,
  thesisflow: GraduationCap,
};

export const IconeAplicacao: LucideIcon = ICONES[APLICACAO_ATUAL];
