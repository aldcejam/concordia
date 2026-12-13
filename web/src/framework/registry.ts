import type React from 'react';
import type { FrozenId, HotId } from './data';
import { ImportView, ProgressView, RankingView, ResourceView, type HotViewProps } from './hotViews';
import {
  ApplyScene,
  HierarchyScene,
  IndependenceScene,
  MeasureScene,
  PrecedenceScene,
  type SceneProps,
} from './scenes';

/** Qual cena anima cada ponto fixo e qual visual mostra cada ponto variável. */
export const SCENES: Record<FrozenId, React.FC<SceneProps>> = {
  hierarquia: HierarchyScene,
  precedencias: PrecedenceScene,
  medicao: MeasureScene,
  independentes: IndependenceScene,
  sugestoes: ApplyScene,
};

export const HOT_VIEWS: Record<HotId, React.FC<HotViewProps>> = {
  recurso: ResourceView,
  progresso: ProgressView,
  recomendacao: RankingView,
  importacao: ImportView,
};
