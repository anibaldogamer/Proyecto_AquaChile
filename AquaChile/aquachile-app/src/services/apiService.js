// En producción, Vercel reenvía /api al backend y conserva la sesión bajo
// el mismo dominio del frontend. En desarrollo, Vite usa su proxy local.
const apiUrl = (path) => path;

const apiRequest = async (path, options = {}) => {
  const headers = { Accept: 'application/json', ...options.headers };
  const isFormData = typeof FormData !== 'undefined' && options.body instanceof FormData;

  if (options.body && !isFormData && typeof options.body !== 'string') {
    headers['Content-Type'] = 'application/json';
    options = { ...options, body: JSON.stringify(options.body) };
  }

  const response = await fetch(apiUrl(path), {
    ...options,
    headers,
    credentials: options.credentials || 'include',
  });
  const contentType = response.headers.get('content-type') || '';
  const payload = contentType.includes('json')
    ? await response.json().catch(() => ({}))
    : await response.text();

  if (!response.ok) {
    const message = typeof payload === 'string'
      ? payload
      : payload.mensaje || payload.message || payload.detail
        || payload.errors?.map?.((item) => item.defaultMessage || item.message || item).join('. ')
        || payload.error || `Error HTTP ${response.status}`;
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }

  return payload;
};

export const authService = {
  obtenerUsuario: () => apiRequest('/api/auth/me'),
  iniciarSesion: (credenciales) => apiRequest('/api/auth/login', {
    method: 'POST',
    body: credenciales,
  }),
  cerrarSesion: () => apiRequest('/api/auth/logout', { method: 'POST' }),
};

export const solicitudService = {
  listar: () => apiRequest('/api/solicitudes'),
  indicadoresJefatura: () => apiRequest('/api/solicitudes/indicadores-jefatura'),
  cambiarEstado: (idSolicitud, datos) => apiRequest(`/api/solicitudes/${idSolicitud}/estado`, {
    method: 'PATCH',
    body: datos,
  }),
  generarFeedbackIa: (idSolicitud, idLog) => apiRequest(
    `/api/solicitudes/${idSolicitud}/evaluaciones/${idLog}/feedback-ia`,
    { method: 'POST' }
  ),
  historialEvaluaciones: (idSolicitud) => apiRequest(`/api/solicitudes/${idSolicitud}/evaluaciones`),
};

export const candidatoService = {
  obtener: (idCandidato) => apiRequest(`/api/candidatos/${idCandidato}`),
  urlCv: (idCandidato) => apiUrl(`/api/candidatos/${idCandidato}/cv`),
  registrar: (datosFormulario) => apiRequest('/api/candidatos', {
    method: 'POST',
    body: datosFormulario,
  }),
};

export const postulacionPublicaService = {
  estadisticas: () => apiRequest('/api/postulaciones-publicas/estadisticas'),
  listar: (pagina = 0) => apiRequest(`/api/postulaciones-publicas?pagina=${pagina}&tamano=10`),
  revisar: (id, datos) => apiRequest(`/api/postulaciones-publicas/${id}/revision`, { method: 'PATCH', body: datos }),
  urlCv: (idPostulacion) => apiUrl(`/api/postulaciones-publicas/${idPostulacion}/cv`),
  registrar: (datosFormulario) => apiRequest('/api/postulaciones-publicas', {
    method: 'POST',
    body: datosFormulario,
  }),
};

export const ofertaService = {
  listarAdmin: () => apiRequest('/api/ofertas/admin'),
  listarPublicadas: () => apiRequest('/api/ofertas'),
  crear: (oferta) => apiRequest('/api/ofertas', { method: 'POST', body: oferta }),
  actualizar: (id, oferta) => apiRequest(`/api/ofertas/${id}`, { method: 'PUT', body: oferta }),
  cambiarPublicacion: (id, publicada) => apiRequest(`/api/ofertas/${id}/publicacion?publicada=${publicada}`, { method: 'PATCH' }),
};

export const catalogoCargoService = {
  listar: () => apiRequest('/api/catalogos/cargos'),
};
