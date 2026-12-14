import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import LogoNavegacion from '../components/LogoNavegacion';
import { authService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  authService: { obtenerUsuario: vi.fn() },
}));

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
});

const renderLogo = (tieneSesion) => render(
  <MemoryRouter initialEntries={['/login']}>
    <Routes>
      <Route path="/login" element={<LogoNavegacion tieneSesion={tieneSesion} />} />
      <Route path="/dashboard" element={<h1>Panel de control</h1>} />
    </Routes>
  </MemoryRouter>
);

describe('LogoNavegacion', () => {
  it('vuelve directamente al panel cuando ya existe una sesión', async () => {
    const user = userEvent.setup();
    renderLogo(true);
    expect(screen.getByRole('img', { name: 'AquaChile' })).toHaveAttribute('src', '/AquaChileLogoBlanco.png');
    await user.click(screen.getByRole('button', { name: 'Ir al inicio del sistema' }));
    expect(await screen.findByRole('heading', { name: 'Panel de control' })).toBeInTheDocument();
    expect(authService.obtenerUsuario).not.toHaveBeenCalled();
  });

  it('verifica la sesión antes de navegar al panel', async () => {
    const user = userEvent.setup();
    authService.obtenerUsuario.mockResolvedValue({ rol: 'ANALISTA' });
    renderLogo(false);
    await user.click(screen.getByRole('button', { name: 'Ir al inicio del sistema' }));
    expect(await screen.findByRole('heading', { name: 'Panel de control' })).toBeInTheDocument();
    expect(authService.obtenerUsuario).toHaveBeenCalledOnce();
  });

  it('redirige a inicio de sesión cuando la sesión no es válida', async () => {
    const user = userEvent.setup();
    authService.obtenerUsuario.mockRejectedValue(new Error('No autorizado'));
    renderLogo(false);
    await user.click(screen.getByRole('button', { name: 'Ir al inicio del sistema' }));
    expect(await screen.findByRole('button', { name: 'Ir al inicio del sistema' })).toBeInTheDocument();
    expect(authService.obtenerUsuario).toHaveBeenCalledOnce();
  });
});
