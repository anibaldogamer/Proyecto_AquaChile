import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authService, catalogoCargoService, ofertaService } from '../services/apiService';
import LogoNavegacion from './LogoNavegacion';
import './AdminOfertas.css';

const formularioVacio = () => ({
  cargo: '', familiaCargo: '', ubicacion: '', modalidad: 'PRESENCIAL',
  fechaPublicacion: new Date(Date.now() - new Date().getTimezoneOffset() * 60_000).toISOString().slice(0, 10), cupos: '1',
  descripcion: '', funciones: '', requisitos: '', beneficios: '',
  rentaMinima: '', rentaMaxima: '', publicada: false,
});

export default function AdminOfertas() {
  const navigate = useNavigate();
  const [usuario, setUsuario] = useState(null);
  const [ofertas, setOfertas] = useState([]);
  const [catalogoCargos, setCatalogoCargos] = useState({});
  const [formulario, setFormulario] = useState(formularioVacio);
  const [ofertaEditando, setOfertaEditando] = useState(null);
  const [mostrarFormulario, setMostrarFormulario] = useState(false);
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');

  const cargar = async () => {
    setCargando(true);
    setError('');
    try {
      const sesion = await authService.obtenerUsuario();
      setUsuario(sesion);
      if (sesion?.rol !== 'ADMIN') return;
      const [registros, catalogo] = await Promise.all([
        ofertaService.listarAdmin(), catalogoCargoService.listar(),
      ]);
      setOfertas(Array.isArray(registros) ? registros : []);
      setCatalogoCargos(catalogo || {});
    } catch (err) {
      setError(err.message || 'No fue posible cargar las ofertas.');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => { cargar(); }, []);

  const abrirNueva = () => {
    setOfertaEditando(null);
    setFormulario(formularioVacio());
    setMensaje('');
    setError('');
    setMostrarFormulario(true);
  };

  const editar = (oferta) => {
    setOfertaEditando(oferta.idOferta);
    setFormulario({ ...oferta,
      fechaPublicacion: oferta.fechaPublicacion || '',
      cupos: String(oferta.cupos ?? 1),
      rentaMinima: oferta.rentaMinima ?? '',
      rentaMaxima: oferta.rentaMaxima ?? '',
    });
    setMensaje('');
    setError('');
    setMostrarFormulario(true);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const cambiarCampo = (event) => {
    const { name, value } = event.target;
    setFormulario((actual) => ({ ...actual, [name]: value }));
  };

  const guardar = async (event) => {
    event.preventDefault();
    setGuardando(true);
    setError('');
    setMensaje('');
    const datos = {
      ...formulario,
      cupos: Number(formulario.cupos),
      rentaMinima: formulario.rentaMinima === '' ? null : Number(formulario.rentaMinima),
      rentaMaxima: formulario.rentaMaxima === '' ? null : Number(formulario.rentaMaxima),
    };
    try {
      if (ofertaEditando) await ofertaService.actualizar(ofertaEditando, datos);
      else await ofertaService.crear(datos);
      setMensaje(ofertaEditando ? 'Oferta actualizada.' : 'Oferta creada como borrador.');
      setMostrarFormulario(false);
      setOfertaEditando(null);
      setFormulario(formularioVacio());
      await cargar();
    } catch (err) {
      setError(err.message || 'No fue posible guardar la oferta.');
    } finally {
      setGuardando(false);
    }
  };

  const alternarPublicacion = async (oferta) => {
    setError('');
    setMensaje('');
    try {
      await ofertaService.cambiarPublicacion(oferta.idOferta, !oferta.publicada);
      setMensaje(oferta.publicada ? 'La oferta quedó como borrador.' : 'La oferta quedó publicada.');
      await cargar();
    } catch (err) {
      setError(err.message || 'No fue posible cambiar la publicación.');
    }
  };

  const formatearRenta = (oferta) => {
    if (!oferta.rentaMinima && !oferta.rentaMaxima) return 'No informada';
    const formato = (valor) => Number(valor).toLocaleString('es-CL');
    if (oferta.rentaMinima && oferta.rentaMaxima) return `$${formato(oferta.rentaMinima)} – $${formato(oferta.rentaMaxima)}`;
    return `$${formato(oferta.rentaMinima || oferta.rentaMaxima)}`;
  };

  const cabecera = (
    <header className="admin-app-header">
      <div className="admin-app-header-inner">
        <div className="admin-app-brand">
          <LogoNavegacion imageClassName="admin-app-logo" tieneSesion={usuario !== null} />
          <span className="admin-app-divider" />
          <span className="admin-app-module">Módulo de Reclutamiento y Selección</span>
        </div>
        <button type="button" className="admin-return-button" onClick={() => navigate('/dashboard')}>
          ← Volver al panel
        </button>
      </div>
    </header>
  );

  if (!cargando && usuario?.rol !== 'ADMIN') {
    return <main className="admin-offers-page">{cabecera}<section className="admin-offers-notice">
      <h1>Acceso solo para administración</h1>
      <p>Esta sección permite gestionar las ofertas laborales.</p>
    </section></main>;
  }

  return (
    <main className="admin-offers-page">
      {cabecera}
      <div className="admin-offers-content">
        <header className="admin-offers-header">
        <div><p className="admin-offers-kicker">ADMINISTRACIÓN</p><h1>Ofertas laborales</h1>
          <p>Crea y administra las oportunidades de trabajo de AquaChile.</p></div>
        {!mostrarFormulario && <button className="dashboard-primary-button" onClick={abrirNueva}>+ Crear oferta</button>}
      </header>

      {error && <div className="admin-offers-alert error" role="alert">{error}</div>}
      {mensaje && <div className="admin-offers-alert success" role="status">{mensaje}</div>}

      {mostrarFormulario && <section className="admin-offer-form-card">
        <div className="admin-offer-form-heading">
          <div><h2>{ofertaEditando ? 'Editar oferta' : 'Crear oferta laboral'}</h2>
            <p>Completa los detalles. La nueva oferta se guardará como borrador.</p></div>
          <button type="button" className="admin-back-link" onClick={() => setMostrarFormulario(false)}>Cerrar</button>
        </div>
        <form onSubmit={guardar}>
          <div className="admin-offer-form-grid">
            <label>Familia o categoría *<select name="familiaCargo" value={formulario.familiaCargo}
              onChange={(event) => setFormulario((actual) => ({ ...actual, familiaCargo: event.target.value, cargo: '' }))} required>
              <option value="">Seleccionar familia</option>
              {Object.keys(catalogoCargos).map((familia) => <option key={familia} value={familia}>{familia}</option>)}
            </select></label>
            <label>Cargo *<select name="cargo" value={formulario.cargo} onChange={cambiarCampo}
              disabled={!formulario.familiaCargo} required>
              <option value="">Seleccionar cargo</option>
              {(catalogoCargos[formulario.familiaCargo] || []).map((cargo) => <option key={cargo} value={cargo}>{cargo}</option>)}
            </select></label>
            <label>Ubicación *<input name="ubicacion" value={formulario.ubicacion} onChange={cambiarCampo} maxLength="150" placeholder="Ej. Puerto Montt, Los Lagos" required /></label>
            <label>Modalidad *<select name="modalidad" value={formulario.modalidad} onChange={cambiarCampo} required>
              <option value="PRESENCIAL">Presencial</option><option value="HIBRIDA">Híbrida</option><option value="REMOTA">Remota</option>
            </select></label>
            <label>Fecha de publicación *<input type="date" name="fechaPublicacion" value={formulario.fechaPublicacion} onChange={cambiarCampo} required /></label>
            <label>Cupos *<input type="number" name="cupos" min="1" step="1" value={formulario.cupos} onChange={cambiarCampo} required /></label>
            <label>Renta mínima (CLP)<input type="number" name="rentaMinima" min="0" value={formulario.rentaMinima} onChange={cambiarCampo} placeholder="Opcional" /></label>
            <label>Renta máxima (CLP)<input type="number" name="rentaMaxima" min="0" value={formulario.rentaMaxima} onChange={cambiarCampo} placeholder="Opcional" /></label>
            <label className="wide">Descripción *<textarea name="descripcion" value={formulario.descripcion} onChange={cambiarCampo} rows="3" required /></label>
            <label className="wide">Funciones principales *<textarea name="funciones" value={formulario.funciones} onChange={cambiarCampo} rows="3" required /></label>
            <label className="wide">Requisitos *<textarea name="requisitos" value={formulario.requisitos} onChange={cambiarCampo} rows="3" required /></label>
            <label className="wide">Beneficios *<textarea name="beneficios" value={formulario.beneficios} onChange={cambiarCampo} rows="3" required /></label>
          </div>
          {error && <p className="admin-inline-error" role="alert">{error}</p>}
          <div className="admin-offer-form-actions">
            <button type="button" className="dashboard-secondary-button" onClick={() => setMostrarFormulario(false)} disabled={guardando}>Cancelar</button>
            <button type="submit" className="dashboard-primary-button" disabled={guardando}>{guardando ? 'Guardando…' : 'Guardar borrador'}</button>
          </div>
        </form>
      </section>}

      <section className="admin-offer-list-card">
        <div className="admin-offer-list-heading"><div><h2>Ofertas registradas</h2><p>{ofertas.length} en total · {ofertas.filter((oferta) => oferta.publicada).length} publicadas</p></div></div>
        {cargando ? <p className="admin-offer-empty">Cargando ofertas…</p> : ofertas.length === 0 ?
          <div className="admin-offer-empty"><strong>Aún no hay ofertas.</strong><span>Crea una oferta y publícala cuando esté lista.</span></div> :
          <div className="admin-offer-table-wrap"><table><thead><tr><th>CARGO</th><th>UBICACIÓN</th><th>PUBLICACIÓN</th><th>CUPOS</th><th>RENTA</th><th>ESTADO</th><th>ACCIONES</th></tr></thead>
            <tbody>{ofertas.map((oferta) => <tr key={oferta.idOferta}>
              <td><strong>{oferta.cargo}</strong><small>{oferta.familiaCargo} · {oferta.modalidad?.toLowerCase()}</small></td>
              <td>{oferta.ubicacion}</td><td>{oferta.fechaPublicacion || '—'}</td><td>{oferta.cupos}</td><td>{formatearRenta(oferta)}</td>
              <td><span className={`admin-offer-status ${oferta.publicada ? 'published' : ''}`}>{oferta.publicada ? 'Publicada' : 'Borrador'}</span></td>
              <td className="admin-offer-actions"><button type="button" onClick={() => editar(oferta)}>Editar</button>
                <button type="button" className={oferta.publicada ? 'unpublish' : 'publish'} onClick={() => alternarPublicacion(oferta)}>{oferta.publicada ? 'Retirar' : 'Publicar'}</button></td>
            </tr>)}</tbody></table></div>}
      </section>
      </div>
    </main>
  );
}
