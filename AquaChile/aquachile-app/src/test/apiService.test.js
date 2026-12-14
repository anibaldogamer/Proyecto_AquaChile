import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  authService,
  candidatoService,
  catalogoCargoService,
  ofertaService,
  postulacionPublicaService,
  solicitudService,
} from '../services/apiService';

const jsonResponse = (payload, ok = true, status = 200) => ({
  ok,
  status,
  headers: { get: () => 'application/json' },
  json: vi.fn().mockResolvedValue(payload),
  text: vi.fn(),
});

describe('apiService', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({ ok: true })));
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('usa cookie de sesión y serializa credenciales para iniciar sesión', async () => {
    await authService.iniciarSesion({ correo: 'demo@prueba.cl', password: 'clave' });
    expect(fetch).toHaveBeenCalledWith('/api/auth/login', expect.objectContaining({
      method: 'POST',
      credentials: 'include',
      headers: expect.objectContaining({ Accept: 'application/json', 'Content-Type': 'application/json' }),
      body: JSON.stringify({ correo: 'demo@prueba.cl', password: 'clave' }),
    }));
    await authService.obtenerUsuario();
    await authService.cerrarSesion();
    expect(fetch).toHaveBeenNthCalledWith(3, '/api/auth/logout', expect.objectContaining({ method: 'POST' }));
  });

  it('invoca servicios de candidatos y conserva el formulario multipart', async () => {
    const form = new FormData();
    form.append('nombre', 'Eva');
    await candidatoService.obtener(7);
    expect(candidatoService.urlCv(7)).toBe('/api/candidatos/7/cv');
    await candidatoService.registrar(form);
    const [, options] = fetch.mock.calls[1];
    expect(options.body).toBe(form);
    expect(options.headers).not.toHaveProperty('Content-Type');
  });

  it('expone operaciones de solicitudes, postulaciones y ofertas con sus rutas', async () => {
    await solicitudService.listar();
    await solicitudService.cambiarEstado(4, { estado: 'En proceso' });
    await solicitudService.generarFeedbackIa(4, 8);
    await solicitudService.historialEvaluaciones(4);
    await postulacionPublicaService.estadisticas();
    await postulacionPublicaService.listar(2);
    await postulacionPublicaService.revisar(9, { decision: 'ACEPTADA' });
    expect(postulacionPublicaService.urlCv(9)).toBe('/api/postulaciones-publicas/9/cv');
    await postulacionPublicaService.registrar(new FormData());
    await ofertaService.listarAdmin();
    await ofertaService.listarPublicadas();
    await ofertaService.crear({ cargo: 'Técnico' });
    await ofertaService.actualizar(3, { cargo: 'Técnico senior' });
    await ofertaService.cambiarPublicacion(3, true);
    await catalogoCargoService.listar();

    expect(fetch.mock.calls.map(([url]) => url)).toEqual([
      '/api/solicitudes', '/api/solicitudes/4/estado',
      '/api/solicitudes/4/evaluaciones/8/feedback-ia', '/api/solicitudes/4/evaluaciones',
      '/api/postulaciones-publicas/estadisticas', '/api/postulaciones-publicas?pagina=2&tamano=10',
      '/api/postulaciones-publicas/9/revision', '/api/postulaciones-publicas',
      '/api/ofertas/admin', '/api/ofertas', '/api/ofertas', '/api/ofertas/3',
      '/api/ofertas/3/publicacion?publicada=true', '/api/catalogos/cargos',
    ]);
  });

  it('construye errores legibles desde respuestas JSON, validaciones y texto', async () => {
    fetch.mockResolvedValueOnce(jsonResponse({ mensaje: 'No autorizado' }, false, 401));
    await expect(authService.obtenerUsuario()).rejects.toMatchObject({ message: 'No autorizado', status: 401 });

    fetch.mockResolvedValueOnce(jsonResponse({ errors: [{ defaultMessage: 'Correo inválido' }] }, false, 400));
    await expect(solicitudService.listar()).rejects.toMatchObject({ message: 'Correo inválido', status: 400 });

    fetch.mockResolvedValueOnce({
      ok: false, status: 503, headers: { get: () => 'text/plain' },
      text: vi.fn().mockResolvedValue('Servicio temporalmente no disponible'),
    });
    await expect(ofertaService.listarPublicadas()).rejects.toMatchObject({
      message: 'Servicio temporalmente no disponible', status: 503,
    });

    fetch.mockResolvedValueOnce({
      ok: false, status: 500, headers: { get: () => 'application/json' },
      json: vi.fn().mockRejectedValue(new Error('json inválido')),
      text: vi.fn(),
    });
    await expect(catalogoCargoService.listar()).rejects.toMatchObject({ message: 'Error HTTP 500' });
  });
});
