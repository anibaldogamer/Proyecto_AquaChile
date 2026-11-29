import {
  BrowserRouter,
  Navigate,
  Route,
  Routes,
  useNavigate,
} from 'react-router-dom';

import Login from './components/Login';
import RutaProtegida from './components/RutaProtegida';
import DashboardAquaChile from './components/Dashboard';
import ModuloLayout from './layouts/ModuloLayout';
import FormularioCandidatoAquaChile from './components/FormularioCandidato';
import AdminOfertas from './components/AdminOfertas';
import Oportunidades from './components/Oportunidades';

function RutasAplicacion() {
  const navigate = useNavigate();

  return (
    <Routes>
      <Route path="/login" element={<Login />} />

    <Route
      path="/dashboard"
      element={
        <RutaProtegida>
          <ModuloLayout>
            <DashboardAquaChile
              onNavigateToForm={() => navigate('/candidatos/nuevo')}
            />
          </ModuloLayout>
        </RutaProtegida>
      }
    />

      <Route
        path="/candidatos/nuevo"
        element={
          <RutaProtegida>
            <FormularioCandidatoAquaChile />
          </RutaProtegida>
        }
      />

      <Route
        path="/admin/ofertas"
        element={
          <RutaProtegida>
            <ModuloLayout>
              <AdminOfertas />
            </ModuloLayout>
          </RutaProtegida>
        }
      />

      <Route
        path="/postulacion"
        element={<FormularioCandidatoAquaChile modo="publico" />}
      />
      <Route path="/oportunidades" element={<Oportunidades />} />

      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}

function App() {
  return (
    <BrowserRouter>
      <RutasAplicacion />
    </BrowserRouter>
  );
}

export default App;
