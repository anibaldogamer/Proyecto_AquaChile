import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

import RutaProtegida from '../components/RutaProtegida';
import { authService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  authService: { obtenerUsuario: vi.fn() },
}));

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe('RutaProtegida', () => {
  beforeEach(() => vi.clearAllMocks());

  it('redirige al inicio de sesión cuando no existe una sesión válida', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    authService.obtenerUsuario.mockRejectedValue(new Error('No autenticado'));

    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <Routes>
          <Route path="/dashboard" element={<RutaProtegida><p>Contenido privado</p></RutaProtegida>} />
          <Route path="/login" element={<h1>Inicio de sesión</h1>} />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByRole('heading', { name: 'Inicio de sesión' })).toBeInTheDocument();
    expect(screen.queryByText('Contenido privado')).not.toBeInTheDocument();
    expect(consoleError).toHaveBeenCalled();
  });
});
