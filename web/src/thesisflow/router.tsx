import { Routes, Route, Navigate } from 'react-router-dom';
import ThesisFlowProjetosPage from './pages/ThesisFlowProjetosPage';
import ThesisFlowNovoProjetoPage from './pages/ThesisFlowNovoProjetoPage';
import ThesisFlowTrilhaPage from './pages/ThesisFlowTrilhaPage';
import ThesisFlowDependenciasPage from './pages/ThesisFlowDependenciasPage';

export default function ThesisFlowRouter() {
  return (
    <Routes>
      <Route path="/" element={<ThesisFlowProjetosPage />} />
      <Route path="/novo" element={<ThesisFlowNovoProjetoPage />} />
      <Route path="/projetos/:projetoId" element={<ThesisFlowTrilhaPage />} />
      <Route path="/projetos/:projetoId/dependencias" element={<ThesisFlowDependenciasPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
