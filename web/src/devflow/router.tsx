import { Routes, Route, Navigate } from 'react-router-dom';
import DevFlowProjetosPage from './pages/DevFlowProjetosPage';
import DevFlowNovoProjetoPage from './pages/DevFlowNovoProjetoPage';
import DevFlowTrilhaPage from './pages/DevFlowTrilhaPage';
import DevFlowDependenciasPage from './pages/DevFlowDependenciasPage';

export default function DevFlowRouter() {
  return (
    <Routes>
      <Route path="/" element={<DevFlowProjetosPage />} />
      <Route path="/novo" element={<DevFlowNovoProjetoPage />} />
      <Route path="/projetos/:projetoId" element={<DevFlowTrilhaPage />} />
      <Route path="/projetos/:projetoId/dependencias" element={<DevFlowDependenciasPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
