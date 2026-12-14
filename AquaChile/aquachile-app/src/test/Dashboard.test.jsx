import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';

import Dashboard from '../components/Dashboard';
import { authService, candidatoService, postulacionPublicaService, solicitudService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  authService: { obtenerUsuario: vi.fn(), cerrarSesion: vi.fn() },
  candidatoService: { obtener: vi.fn(), urlCv: vi.fn((id) => `/api/candidatos/${id}/cv`) },
  postulacionPublicaService: {
    estadisticas: vi.fn(), listar: vi.fn(), revisar: vi.fn(),
    urlCv: vi.fn((id) => `/api/postulaciones-publicas/${id}/cv`),
  },
  solicitudService: {
    listar: vi.fn(), cambiarEstado: vi.fn(), generarFeedbackIa: vi.fn(), historialEvaluaciones: vi.fn(),
  },
}));

const solicitud = {
  idSolicitud: 77,
  idCandidato: 31,
  nombreCandidato: 'Eva Prueba',
  familiaCargo: 'Piscicultura y Alevinaje',
  cargo: 'Técnico en Acuicultura',
  fechaSolicitud: '2026-11-29',
  estado: 'Pendiente',
};

const renderDashboard = () => render(
  <MemoryRouter><Dashboard onNavigateToForm={vi.fn()} /></MemoryRouter>
);

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe('Dashboard - flujo del evaluador', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    authService.obtenerUsuario.mockResolvedValue({ nombre: 'Evaluador Prueba', rol: 'EVALUADOR' });
    solicitudService.listar.mockResolvedValue([solicitud]);
    solicitudService.cambiarEstado.mockResolvedValue({ idLog: 450 });
    solicitudService.generarFeedbackIa.mockResolvedValue({
      idLog: 450,
      estadoAnalisisIa: 'SIN_EVIDENCIA',
      resultadoIa: { mensaje: 'CV de prueba sin evidencia suficiente.' },
    });
    postulacionPublicaService.estadisticas.mockResolvedValue({ total: 0, pendientes: 0 });
    postulacionPublicaService.listar.mockResolvedValue({ elementos: [], totalPaginas: 0, totalElementos: 0 });
  });

  it('exige un comentario antes de guardar un cambio de estado y lo envía', async () => {
    const user = userEvent.setup();
    renderDashboard();
    const row = await screen.findByRole('row', { name: /sol-77/i });
    await user.selectOptions(within(row).getByRole('combobox'), 'En proceso');

    const dialog = screen.getByRole('dialog', { name: /registrar resultado de entrevista/i });
    const saveButton = within(dialog).getByRole('button', { name: /guardar y generar feedback/i });
    expect(saveButton).toBeDisabled();

    await user.type(within(dialog).getByLabelText(/comentario o resumen de la entrevista/i), 'Explicó su experiencia y conocimientos técnicos.');
    expect(saveButton).toBeEnabled();
    await user.click(saveButton);

    await waitFor(() => expect(solicitudService.cambiarEstado).toHaveBeenCalledWith(77, {
      estado: 'En proceso',
      comentarioEvaluador: 'Explicó su experiencia y conocimientos técnicos.',
      resultadoSeleccion: null,
    }));
    expect(await screen.findByText(/el cambio de estado y el comentario sí quedaron guardados/i)).toBeInTheDocument();
    expect(solicitudService.generarFeedbackIa).toHaveBeenCalledWith(77, 450);
  });

  it('exige el resultado de selección al finalizar una solicitud', async () => {
    const user = userEvent.setup();
    renderDashboard();
    const row = await screen.findByRole('row', { name: /sol-77/i });
    await user.selectOptions(within(row).getByRole('combobox'), 'Finalizada');

    const dialog = screen.getByRole('dialog', { name: /registrar resultado de entrevista/i });
    const saveButton = within(dialog).getByRole('button', { name: /guardar y generar feedback/i });
    await user.type(within(dialog).getByLabelText(/comentario o resumen de la entrevista/i), 'Entrevista completada para prueba.');
    expect(saveButton).toBeDisabled();

    await user.click(within(dialog).getByLabelText('Seleccionado'));
    expect(saveButton).toBeEnabled();
    await user.click(saveButton);

    await waitFor(() => expect(solicitudService.cambiarEstado).toHaveBeenCalledWith(77, {
      estado: 'Finalizada',
      comentarioEvaluador: 'Entrevista completada para prueba.',
      resultadoSeleccion: 'SELECCIONADO',
    }));
  });

  it('filtra solicitudes por texto, familia y estado y muestra las finalizadas', async () => {
    const user = userEvent.setup();
    solicitudService.listar.mockResolvedValue([
      solicitud,
      { ...solicitud, idSolicitud: 78, nombreCandidato: 'Luis Demo', familiaCargo: 'Operaciones', estado: 'En proceso' },
      { ...solicitud, idSolicitud: 79, nombreCandidato: 'Ana Demo', estado: 'Finalizada', resultadoSeleccion: 'SELECCIONADO' },
    ]);
    renderDashboard();

    expect(await screen.findByRole('row', { name: /sol-77/i })).toBeInTheDocument();
    expect(screen.getByText('67% (2)')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Buscar solicitud'), 'Luis');
    expect(screen.getByRole('row', { name: /sol-78/i })).toBeInTheDocument();
    expect(screen.queryByRole('row', { name: /sol-77/i })).not.toBeInTheDocument();

    await user.clear(screen.getByLabelText('Buscar solicitud'));
    await user.selectOptions(screen.getByLabelText('Familia de cargo'), 'Operaciones');
    expect(screen.getByRole('row', { name: /sol-78/i })).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText('Estado de solicitud'), 'En proceso');
    expect(screen.getByRole('row', { name: /sol-78/i })).toBeInTheDocument();
    await user.selectOptions(screen.getByLabelText('Familia de cargo'), '');
    await user.click(screen.getByRole('button', { name: /ver finalizadas/i }));
    expect(screen.getByRole('heading', { name: 'SOLICITUDES FINALIZADAS' })).toBeInTheDocument();
    expect(screen.getByText('Seleccionado')).toBeInTheDocument();
  });

  it('despliega datos e historial del candidato y permite consultar su CV', async () => {
    const user = userEvent.setup();
    candidatoService.obtener.mockResolvedValue({
      idCandidato: 31, nombre: 'Eva Prueba', correo: 'eva@prueba.cl', telefono: '+56 9 1234 5678', cvPath: 'cv/eva.pdf',
    });
    solicitudService.historialEvaluaciones.mockResolvedValue([{
      id: 460, estadoAnterior: 'Pendiente', estadoNuevo: 'En proceso',
      fechaCambio: '2026-12-01T10:00:00', nombreEvaluador: 'Evaluador Demo',
      comentarioEvaluador: 'Experiencia pertinente', estadoAnalisisIa: 'HISTORICO',
    }]);
    const open = vi.spyOn(window, 'open').mockImplementation(() => null);
    renderDashboard();

    await user.click(await screen.findByRole('button', { name: /eva prueba/i }));
    expect(await screen.findByText('eva@prueba.cl')).toBeInTheDocument();
    expect(screen.getByText('Experiencia pertinente')).toBeInTheDocument();
    expect(screen.getByText(/registro histórico previo/i)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Ver CV' }));
    expect(open).toHaveBeenCalledWith('/api/candidatos/31/cv', '_blank');
    await user.click(screen.getByRole('button', { name: /eva prueba/i }));
    expect(screen.queryByText('eva@prueba.cl')).not.toBeInTheDocument();
  });

  it('presenta fallos de carga del dashboard y de detalle del candidato', async () => {
    const user = userEvent.setup();
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    solicitudService.listar.mockRejectedValueOnce(new Error('API caída'));
    renderDashboard();
    expect(await screen.findByText(/no fue posible cargar las solicitudes/i)).toBeInTheDocument();
    expect(screen.getByText('No hay solicitudes para mostrar.')).toBeInTheDocument();
    expect(consoleError).toHaveBeenCalled();

    cleanup();
    solicitudService.listar.mockResolvedValueOnce([solicitud]);
    authService.obtenerUsuario.mockResolvedValue({ nombre: 'Evaluador Prueba', rol: 'EVALUADOR' });
    candidatoService.obtener.mockRejectedValueOnce(new Error('No disponible'));
    renderDashboard();
    await user.click(await screen.findByRole('button', { name: /eva prueba/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/no fue posible cargar la información/i);
  });

  it('muestra bandeja externa, valida la revisión y registra el rechazo', async () => {
    const user = userEvent.setup();
    authService.obtenerUsuario.mockResolvedValue({ nombre: 'Analista Demo', rol: 'ANALISTA_RECLUTAMIENTO' });
    postulacionPublicaService.estadisticas.mockResolvedValue({ total: 3, pendientes: 1 });
    postulacionPublicaService.listar.mockResolvedValue({
      elementos: [{ id: 91, nombre: 'Marta Ficticia', correo: 'marta@prueba.cl', telefono: '',
        familiaCargo: 'Operaciones', cargo: 'Técnico', fechaPostulacion: null, estado: 'PENDIENTE', tieneCv: false }],
      totalPaginas: 1, totalElementos: 1,
    });
    postulacionPublicaService.revisar.mockResolvedValue({ estado: 'RECHAZADA' });
    renderDashboard();

    expect(await screen.findByText('Marta Ficticia')).toBeInTheDocument();
    expect(screen.getByText('Sin CV')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Rechazar' }));
    const dialog = screen.getByRole('dialog', { name: /rechazar postulación/i });
    await user.type(within(dialog).getByLabelText(/comentario de revisión/i), 'No cumple el requisito del cargo.');
    await user.click(within(dialog).getByRole('button', { name: /confirmar rechazo/i }));

    await waitFor(() => expect(postulacionPublicaService.revisar).toHaveBeenCalledWith(91, {
      decision: 'RECHAZADA', comentario: 'No cumple el requisito del cargo.',
    }));
    expect(await screen.findByRole('status')).toHaveTextContent(/postulación rechazada/i);
  });

  it('presenta errores al revisar postulaciones externas', async () => {
    const user = userEvent.setup();
    authService.obtenerUsuario.mockResolvedValue({ nombre: 'Analista Demo', rol: 'ANALISTA' });
    postulacionPublicaService.listar.mockResolvedValue({
      elementos: [{ id: 92, nombre: 'Candidato Demo', correo: 'demo@prueba.cl', cargo: 'Técnico', tieneCv: true }],
      totalPaginas: 2, totalElementos: 11,
    });
    postulacionPublicaService.revisar.mockRejectedValue(new Error('No se pudo guardar'));
    renderDashboard();

    expect(await screen.findByRole('link', { name: /ver cv/i })).toHaveAttribute('href', '/api/postulaciones-publicas/92/cv');
    await user.click(screen.getByRole('button', { name: 'Aceptar' }));
    const dialog = screen.getByRole('dialog', { name: /aceptar postulación/i });
    await user.click(within(dialog).getByRole('button', { name: /aceptar y crear solicitud/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo guardar');
    expect(screen.getByText('Página 1 de 2')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    await waitFor(() => expect(postulacionPublicaService.listar).toHaveBeenCalledWith(1));
  });

  it('muestra el resultado IA completo y su evidencia después de guardar el cambio', async () => {
    const user = userEvent.setup();
    solicitudService.generarFeedbackIa.mockResolvedValue({
      idLog: 450,
      estadoAnalisisIa: 'COMPLETADA',
      puntuacionIa: 6.2,
      resultadoIa: {
        notaFinal: 6.2,
        mensaje: 'Sugerencia orientativa',
        feedback: 'Cuenta con experiencia pertinente al cargo.',
        notaExperiencia: 6.5,
        notaCompetencias: 6,
        notaEntrevista: 6,
        experienciaRelacionada: 'Experiencia en acuicultura',
        cargoAlternativo: 'Asistente de cultivo',
        ponderacion: { experiencia: 40, competencias: 35, entrevista: 25 },
        fortalezas: ['Experiencia comprobable'],
        brechas: ['Falta curso específico'],
        evidencias: [{ criterio: 'Experiencia', fuente: 'CV', detalle: 'Dos años en el área' }],
      },
    });
    renderDashboard();
    const row = await screen.findByRole('row', { name: /sol-77/i });
    await user.selectOptions(within(row).getByRole('combobox'), 'En proceso');
    const dialog = screen.getByRole('dialog', { name: /registrar resultado de entrevista/i });
    await user.type(within(dialog).getByLabelText(/comentario o resumen/i), 'Relató su experiencia reciente.');
    await user.click(within(dialog).getByRole('button', { name: /guardar y generar feedback/i }));

    expect(await screen.findByText('Sugerencia orientativa')).toBeInTheDocument();
    expect(screen.getByText('Experiencia comprobable')).toBeInTheDocument();
    expect(screen.getByText('Asistente de cultivo')).toBeInTheDocument();
    await user.click(screen.getByText('Ver evidencia usada para la nota'));
    expect(screen.getByText(/dos años en el área/i)).toBeInTheDocument();
  });

  it('permite reintentar un análisis IA fallido luego de persistir el estado', async () => {
    const user = userEvent.setup();
    solicitudService.generarFeedbackIa
      .mockRejectedValueOnce(new Error('Gemini no disponible'))
      .mockResolvedValueOnce({
        idLog: 450, estadoAnalisisIa: 'SIN_EVIDENCIA',
        resultadoIa: { mensaje: 'No hay evidencia suficiente para asignar una nota.' },
      });
    renderDashboard();
    const row = await screen.findByRole('row', { name: /sol-77/i });
    await user.selectOptions(within(row).getByRole('combobox'), 'En proceso');
    const dialog = screen.getByRole('dialog', { name: /registrar resultado de entrevista/i });
    await user.type(within(dialog).getByLabelText(/comentario o resumen/i), 'Entrevista registrada para revisión.');
    await user.click(within(dialog).getByRole('button', { name: /guardar y generar feedback/i }));

    expect(await screen.findAllByText('Gemini no disponible')).toHaveLength(2);
    await user.click(screen.getByRole('button', { name: /reintentar análisis/i }));
    expect(await screen.findAllByText(/no hay evidencia suficiente/i)).toHaveLength(2);
    expect(solicitudService.generarFeedbackIa).toHaveBeenCalledTimes(2);
  });

  it('muestra el error del backend al guardar un cambio de estado', async () => {
    const user = userEvent.setup();
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    solicitudService.cambiarEstado.mockRejectedValue(new Error('Transición no permitida'));
    renderDashboard();
    const row = await screen.findByRole('row', { name: /sol-77/i });
    await user.selectOptions(within(row).getByRole('combobox'), 'En proceso');
    const dialog = screen.getByRole('dialog', { name: /registrar resultado de entrevista/i });
    await user.type(within(dialog).getByLabelText(/comentario o resumen/i), 'Comentario de prueba.');
    await user.click(within(dialog).getByRole('button', { name: /guardar y generar feedback/i }));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Transición no permitida');
    expect(consoleError).toHaveBeenCalled();
  });
});
