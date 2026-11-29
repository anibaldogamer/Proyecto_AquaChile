import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authService } from '../services/apiService';
import './LogoNavegacion.css';

export default function LogoNavegacion({ className = '', imageClassName = '', tieneSesion }) {
  const navigate = useNavigate();
  const [comprobando, setComprobando] = useState(false);

  const irAlInicio = async () => {
    if (comprobando) return;
    if (tieneSesion === true) {
      navigate('/dashboard');
      return;
    }
    setComprobando(true);
    try {
      await authService.obtenerUsuario();
      navigate('/dashboard');
    } catch {
      navigate('/login');
    } finally {
      setComprobando(false);
    }
  };

  return <button type="button" className={`logo-navegacion ${className}`.trim()}
    onClick={irAlInicio} disabled={comprobando} aria-label="Ir al inicio del sistema"
    title="Ir al inicio del sistema">
    <img src="/AquaChileLogoBlanco.png" alt="AquaChile" className={imageClassName} />
  </button>;
}
