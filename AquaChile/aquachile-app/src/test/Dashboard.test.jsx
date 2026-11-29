import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';

import Dashboard from '../components/Dashboard';
import { authService, solicitudService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  authService: { obtenerUsuario: vi.fn(), cerrarSesion: vi.fn() },
  candidatoService: { obtener: vi.fn() },
  postulacionPublicaService: { estadisticas: vi.fn(), listar: vi.fn(), revisar: vi.fn() },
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
});
