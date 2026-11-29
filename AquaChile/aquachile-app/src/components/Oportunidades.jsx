import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ofertaService } from '../services/apiService';
import LogoNavegacion from './LogoNavegacion';
import './Oportunidades.css';

export default function Oportunidades() {
  const navigate = useNavigate();
  const [ofertas, setOfertas] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [familia, setFamilia] = useState('');
  const [abierta, setAbierta] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    ofertaService.listarPublicadas()
      .then((data) => setOfertas(Array.isArray(data) ? data : []))
      .catch((err) => setError(err.message || 'No fue posible cargar las ofertas.'))
      .finally(() => setCargando(false));
  }, []);

  const familias = [...new Set(ofertas.map((oferta) => oferta.familiaCargo))].sort();
  const ofertasFiltradas = useMemo(() => ofertas.filter((oferta) => {
    const texto = `${oferta.cargo} ${oferta.familiaCargo} ${oferta.ubicacion}`.toLowerCase();
    return texto.includes(busqueda.trim().toLowerCase()) && (!familia || oferta.familiaCargo === familia);
  }), [ofertas, busqueda, familia]);

  const fecha = (valor) => valor ? new Date(`${valor}T12:00:00`).toLocaleDateString('es-CL') : '—';
  const renta = (oferta) => {
    if (!oferta.rentaMinima && !oferta.rentaMaxima) return 'Renta no informada';
    const fmt = (numero) => `$${Number(numero).toLocaleString('es-CL')}`;
    if (oferta.rentaMinima && oferta.rentaMaxima) return `${fmt(oferta.rentaMinima)} – ${fmt(oferta.rentaMaxima)}`;
    return fmt(oferta.rentaMinima || oferta.rentaMaxima);
  };

  return <main className="opportunities-page">
    <header className="opportunities-header">
      <div className="opportunities-brand">
        <LogoNavegacion className="opportunities-logo-button" imageClassName="opportunities-logo" />
        <span className="opportunities-divider" />
        <span className="opportunities-module">Módulo de Reclutamiento y Selección</span>
      </div>
      <button type="button" onClick={() => navigate('/login')}>Acceso interno</button>
    </header>
    <section className="opportunities-hero">
      <p>TRABAJA CON NOSOTROS</p>
      <h1>Oportunidades laborales</h1>
      <span>Encuentra un cargo que se ajuste a tu experiencia y postula en línea.</span>
    </section>
    <section className="opportunities-content">
      <div className="opportunities-filters">
        <label>Buscar oportunidades<input value={busqueda} onChange={(event) => setBusqueda(event.target.value)} placeholder="Cargo, área o ubicación" /></label>
        <label>Familia de cargo<select value={familia} onChange={(event) => setFamilia(event.target.value)}>
          <option value="">Todas las familias</option>{familias.map((item) => <option key={item} value={item}>{item}</option>)}
        </select></label>
      </div>
      {error && <div className="opportunities-message error" role="alert">{error}</div>}
      {cargando ? <div className="opportunities-message">Cargando ofertas…</div> : !error && ofertasFiltradas.length === 0 ?
        <div className="opportunities-message">No hay ofertas disponibles que coincidan con la búsqueda.</div> :
        <div className="opportunity-cards">{ofertasFiltradas.map((oferta) => <article className="opportunity-card" key={oferta.idOferta}>
          <div className="opportunity-card-top"><span>{oferta.familiaCargo}</span><small>Publicada {fecha(oferta.fechaPublicacion)}</small></div>
          <h2>{oferta.cargo}</h2>
          <div className="opportunity-metadata"><span>⌖ {oferta.ubicacion}</span><span>{oferta.modalidad?.toLowerCase()}</span><span>{oferta.cupos} cupo{oferta.cupos === 1 ? '' : 's'}</span></div>
          <p className="opportunity-description">{oferta.descripcion}</p>
          {abierta === oferta.idOferta && <div className="opportunity-details">
            <p><strong>Funciones principales</strong><br />{oferta.funciones}</p>
            <p><strong>Requisitos</strong><br />{oferta.requisitos}</p>
            <p><strong>Beneficios</strong><br />{oferta.beneficios}</p>
            <p><strong>Renta mensual</strong><br />{renta(oferta)}</p>
          </div>}
          <div className="opportunity-actions">
            <button type="button" className="opportunity-details-button" onClick={() => setAbierta((actual) => actual === oferta.idOferta ? null : oferta.idOferta)}>
              {abierta === oferta.idOferta ? 'Ocultar detalles' : 'Ver detalles'}
            </button>
            <button type="button" className="opportunity-apply-button" onClick={() => navigate(`/postulacion?ofertaId=${oferta.idOferta}`)}>Postular a esta oferta</button>
          </div>
        </article>)}</div>}
    </section>
    <footer className="opportunities-footer">AQUACHILE · OPORTUNIDADES LABORALES</footer>
  </main>;
}
