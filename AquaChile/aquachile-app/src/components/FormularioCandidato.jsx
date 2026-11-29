import { useEffect, useState } from 'react';
import './FormularioCandidato.css';
import { candidatoService, catalogoCargoService, ofertaService, postulacionPublicaService } from '../services/apiService';
import LogoNavegacion from './LogoNavegacion';

export default function FormularioCandidatoAquaChile({
  modo = 'interno',
}) {
  const [formData, setFormData] = useState({
    nombre: '',
    email: '',
    telefono: '',
    idOferta: new URLSearchParams(window.location.search).get('ofertaId') || '',
    familiaCargo: '',
    cargoPostula: '',
    cvFile: null,
    observaciones: '',
  });

  const [errors, setErrors] = useState({});
  const [isSubmitted, setIsSubmitted] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [catalogoCargos, setCatalogoCargos] = useState({});
  const [ofertasDisponibles, setOfertasDisponibles] = useState([]);
  const [cargandoOpciones, setCargandoOpciones] = useState(true);
  const [errorOpciones, setErrorOpciones] = useState('');

  useEffect(() => {
    let vigente = true;
    const cargarOpciones = async () => {
      try {
        setCargandoOpciones(true);
        setErrorOpciones('');
        if (modo === 'publico') {
          const ofertas = await ofertaService.listarPublicadas();
          if (!vigente) return;
          const opciones = Array.isArray(ofertas) ? ofertas : [];
          setOfertasDisponibles(opciones);
          const idDesdeUrl = new URLSearchParams(window.location.search).get('ofertaId');
          if (idDesdeUrl && opciones.some((oferta) => String(oferta.idOferta) === idDesdeUrl)) {
            const oferta = opciones.find((item) => String(item.idOferta) === idDesdeUrl);
            setFormData((actual) => ({ ...actual, idOferta: idDesdeUrl,
              familiaCargo: oferta.familiaCargo, cargoPostula: oferta.cargo }));
          }
        } else {
          const catalogo = await catalogoCargoService.listar();
          if (!vigente) return;
          setCatalogoCargos(catalogo || {});
        }
      } catch (error) {
        if (vigente) setErrorOpciones(error.message || 'No fue posible cargar las opciones.');
      } finally {
        if (vigente) setCargandoOpciones(false);
      }
    };
    cargarOpciones();
    return () => { vigente = false; };
  }, [modo]);

  const familiasDeCargo = Object.keys(catalogoCargos);
  const ofertaSeleccionada = ofertasDisponibles.find(
    (oferta) => String(oferta.idOferta) === String(formData.idOferta)
  );

  const handleChange = (e) => {
    const { name, value } = e.target;

    setFormData((prev) => ({
      ...prev,
      [name]: value,
      ...(name === 'familiaCargo' ? { cargoPostula: '' } : {}),
    }));

    if (errors[name]) {
      setErrors((prev) => ({
        ...prev,
        [name]: null,
      }));
    }
  };

  const handleFileChange = (e) => {
    const archivo = e.target.files?.[0];

    if (!archivo) return;

    setFormData((prev) => ({
      ...prev,
      cvFile: archivo,
    }));

    setErrors((prev) => ({
      ...prev,
      cvFile: null,
    }));
  };

  const validate = () => {
    const newErrors = {};

    if (!formData.nombre.trim()) {
      newErrors.nombre = 'Campo requerido';
    }

    if (!formData.email.trim()) {
      newErrors.email = 'Campo requerido';
    } else if (!/\S+@\S+\.\S+/.test(formData.email)) {
      newErrors.email = 'Correo electrónico inválido';
    }

    if (!formData.telefono.trim()) {
      newErrors.telefono = 'Campo requerido';
    }

    if (modo === 'publico' && !formData.idOferta) {
      newErrors.idOferta = 'Seleccione una oferta disponible';
    } else if (modo === 'publico' && !ofertaSeleccionada) {
      newErrors.idOferta = 'La oferta seleccionada ya no está disponible';
    } else if (modo === 'interno' && !formData.familiaCargo) {
      newErrors.familiaCargo = 'Seleccione una opción';
    }

    if (modo === 'interno' && !catalogoCargos[formData.familiaCargo]?.includes(formData.cargoPostula)) {
      newErrors.cargoPostula = 'Campo requerido';
    }

    if (!formData.cvFile) {
      newErrors.cvFile = 'Adjunte el archivo de CV';
    } else {
      const extension = formData.cvFile.name
        .split('.')
        .pop()
        .toLowerCase();

      if (!['pdf', 'docx'].includes(extension)) {
        newErrors.cvFile = 'Solo se permiten archivos PDF o DOCX';
      }

      if (formData.cvFile.size > 10 * 1024 * 1024) {
        newErrors.cvFile = 'El archivo no puede superar los 10 MB';
      }
    }

    return newErrors;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (isLoading) return;

    const validationErrors = validate();

    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setErrors({});
    setIsSubmitted(false);
    setIsLoading(true);

    try {
      const datos = new FormData();

      datos.append('nombre', formData.nombre.trim());
      datos.append('correo', formData.email.trim());
      datos.append('telefono', formData.telefono.trim());
      datos.append('cvFile', formData.cvFile);

      // Las observaciones solo corresponden al registro interno.
      if (modo === 'interno') {
        datos.append('observaciones', formData.observaciones.trim());
      }

      if (modo === 'publico') {
        datos.append('idOferta', formData.idOferta);
        await postulacionPublicaService.registrar(datos);
      } else {
        datos.append('familiaCargo', formData.familiaCargo);
        datos.append('cargo', formData.cargoPostula);
        await candidatoService.registrar(datos);
      }

      setIsSubmitted(true);

      setFormData({
        nombre: '',
        email: '',
        telefono: '',
        idOferta: '',
        familiaCargo: '',
        cargoPostula: '',
        cvFile: null,
        observaciones: '',
      });

      const archivoInput = document.getElementById('cvFile');

      if (archivoInput) {
        archivoInput.value = '';
      }
    } catch (error) {
      console.error('Error al enviar formulario:', error);

      setErrors({
        envio:
          error.message ||
          'No se pudo enviar el formulario. Inténtelo nuevamente.',
      });
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="formulario-aqua">
      <header className="formulario-header">
        <div className="container formulario-header-inner">
          <div className="d-flex align-items-center gap-3">
            <LogoNavegacion imageClassName="formulario-logo" tieneSesion={modo === 'interno'} />

            <div className="formulario-divider"></div>

            <span className="formulario-module">
              Módulo de Reclutamiento y Selección
            </span>
          </div>

          {modo === 'interno' && (
            <span className="formulario-user">
              Usuario: analista.reclutamiento
            </span>
          )}
        </div>
      </header>

      <main className="container formulario-main">
        <div className="formulario-heading">
          <div>
            <h1>
              {modo === 'publico'
                ? 'Postulación Laboral'
                : 'Registro de Candidato'}
            </h1>

            <p>
              {modo === 'publico'
                ? 'Complete sus antecedentes para postular a una oportunidad laboral en AquaChile.'
                : 'Ingrese los antecedentes para aperturar la ficha de evaluación psicolaboral.'}
            </p>
          </div>

        </div>

        {isSubmitted && (
          <div className="alert alert-success" role="alert">
            {modo === 'publico'
              ? 'Tu postulación ha sido recibida exitosamente y está pendiente de revisión.'
              : 'El candidato, su solicitud y su CV se han registrado exitosamente.'}
          </div>
        )}

        {errors.envio && (
          <div className="alert alert-danger" role="alert">
            {errors.envio}
          </div>
        )}

        {errorOpciones && <div className="alert alert-danger" role="alert">{errorOpciones}</div>}

        <form onSubmit={handleSubmit} noValidate>
          <section className="formulario-card">
            <div className="formulario-section">
              <h2>1. Antecedentes personales</h2>

              <div className="row g-3">
                <div className="col-12 col-md-4">
                  <label className="form-label">
                    Nombre completo <span className="text-danger">*</span>
                  </label>

                  <input
                    type="text"
                    name="nombre"
                    value={formData.nombre}
                    onChange={handleChange}
                    className={`form-control ${errors.nombre ? 'is-invalid' : ''}`}
                    placeholder="Ej: Juan Pérez Morales"
                  />

                  <div className="invalid-feedback">{errors.nombre}</div>
                </div>

                <div className="col-12 col-md-4">
                  <label className="form-label">
                    Correo electrónico <span className="text-danger">*</span>
                  </label>

                  <input
                    type="email"
                    name="email"
                    value={formData.email}
                    onChange={handleChange}
                    className={`form-control ${errors.email ? 'is-invalid' : ''}`}
                    placeholder="ejemplo@dominio.cl"
                  />

                  <div className="invalid-feedback">{errors.email}</div>
                </div>

                <div className="col-12 col-md-4">
                  <label className="form-label">
                    Teléfono de contacto <span className="text-danger">*</span>
                  </label>

                  <input
                    type="tel"
                    name="telefono"
                    value={formData.telefono}
                    onChange={handleChange}
                    className={`form-control ${errors.telefono ? 'is-invalid' : ''}`}
                    placeholder="+56 9 1234 5678"
                  />

                  <div className="invalid-feedback">{errors.telefono}</div>
                </div>
              </div>
            </div>

            <div className="formulario-section">
              <h2>2. Postulación y área</h2>

              {modo === 'publico' ? (
                <div className="row g-3">
                  <div className="col-12">
                    <label className="form-label">Oferta laboral disponible <span className="text-danger">*</span></label>
                    <select name="idOferta" value={formData.idOferta} onChange={(event) => {
                      const oferta = ofertasDisponibles.find((item) => String(item.idOferta) === event.target.value);
                      setFormData((actual) => ({ ...actual, idOferta: event.target.value,
                        familiaCargo: oferta?.familiaCargo || '', cargoPostula: oferta?.cargo || '' }));
                      setErrors((actual) => ({ ...actual, idOferta: null }));
                    }} className={`form-select ${errors.idOferta ? 'is-invalid' : ''}`} required disabled={cargandoOpciones || ofertasDisponibles.length === 0}>
                      <option value="">{cargandoOpciones ? 'Cargando ofertas…' : 'Seleccionar una oferta publicada'}</option>
                      {ofertasDisponibles.map((oferta) => <option key={oferta.idOferta} value={oferta.idOferta}>
                        {oferta.cargo} · {oferta.ubicacion} · {oferta.modalidad.toLowerCase()}
                      </option>)}
                    </select>
                    <div className="invalid-feedback">{errors.idOferta}</div>
                    {!cargandoOpciones && ofertasDisponibles.length === 0 && <p className="form-text">No hay ofertas disponibles para postular en este momento.</p>}
                    {ofertaSeleccionada && <div className="public-offer-selected-summary">
                      <strong>{ofertaSeleccionada.cargo}</strong>
                      <span>{ofertaSeleccionada.familiaCargo} · {ofertaSeleccionada.ubicacion}</span>
                      <span>{ofertaSeleccionada.descripcion}</span>
                    </div>}
                  </div>
                </div>
              ) : (
                <div className="row g-3">
                  <div className="col-12 col-md-6">
                    <label className="form-label">Familia de cargo <span className="text-danger">*</span></label>
                    <select name="familiaCargo" value={formData.familiaCargo} onChange={handleChange}
                      className={`form-select ${errors.familiaCargo ? 'is-invalid' : ''}`} required disabled={cargandoOpciones}>
                      <option value="">{cargandoOpciones ? 'Cargando familias…' : 'Seleccionar familia'}</option>
                      {familiasDeCargo.map((familia) => <option key={familia} value={familia}>{familia}</option>)}
                    </select>
                    <div className="invalid-feedback">{errors.familiaCargo}</div>
                  </div>
                  <div className="col-12 col-md-6">
                    <label className="form-label">Cargo específico <span className="text-danger">*</span></label>
                    <select name="cargoPostula" value={formData.cargoPostula} onChange={handleChange}
                      className={`form-select ${errors.cargoPostula ? 'is-invalid' : ''}`}
                      disabled={!formData.familiaCargo || !catalogoCargos[formData.familiaCargo]?.length || cargandoOpciones} required>
                      <option value="">{cargandoOpciones ? 'Cargando cargos…' : 'Seleccionar cargo'}</option>
                      {(catalogoCargos[formData.familiaCargo] || []).map((cargo) => <option key={cargo} value={cargo}>{cargo}</option>)}
                    </select>
                    <div className="invalid-feedback">{errors.cargoPostula}</div>
                  </div>
                </div>
              )}
            </div>

            <div className="formulario-section">
              <h2>
                {modo === 'publico'
                  ? '3. Currículum Vitae'
                  : '3. Respaldos y observaciones'}
              </h2>

              <div className="mb-4">
                <label className="form-label">
                  Curriculum Vitae <span className="text-danger">*</span>
                </label>

                <input
                  id="cvFile"
                  type="file"
                  accept=".pdf,.docx"
                  onChange={handleFileChange}
                  className={`form-control ${errors.cvFile ? 'is-invalid' : ''}`}
                />

                <div className="form-text">
                  Formatos permitidos: PDF o DOCX. Tamaño máximo: 10 MB.
                </div>

                {errors.cvFile && (
                  <div className="invalid-feedback d-block">
                    {errors.cvFile}
                  </div>
                )}
              </div>

              {modo === 'interno' && (
                <div>
                  <label className="form-label">
                    Observaciones internas
                  </label>

                  <textarea
                    name="observaciones"
                    rows="3"
                    value={formData.observaciones}
                    onChange={handleChange}
                    className="form-control"
                    placeholder="Comentarios adicionales del reclutador..."
                  />
                </div>
              )}
            </div>

            <div className="formulario-actions">
              <button
                type="submit"
                disabled={isLoading || (modo === 'publico' && (cargandoOpciones || ofertasDisponibles.length === 0))}
                className="btn formulario-btn-primary"
              >
                {isLoading
                  ? 'Enviando...'
                  : modo === 'publico'
                    ? 'Enviar postulación'
                    : 'Guardar Candidato'}
              </button>
            </div>
          </section>
        </form>

        <footer className="formulario-footer">
          AQUACHILE · GESTIÓN DE RECLUTAMIENTO Y SELECCIÓN
        </footer>
      </main>
    </div>
  );
}
