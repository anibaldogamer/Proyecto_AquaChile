import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

import Login from '../components/Login';
import { authService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  authService: { iniciarSesion: vi.fn() },
}));

const renderLogin = () => render(
  <MemoryRouter initialEntries={['/login']}>
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/dashboard" element={<h1>Panel protegido</h1>} />
    </Routes>
  </MemoryRouter>
);

afterEach(() => cleanup());

describe('Login', () => {
  beforeEach(() => vi.clearAllMocks());

  it('envía las credenciales y entra al panel cuando son válidas', async () => {
    const user = userEvent.setup();
    authService.iniciarSesion.mockResolvedValue({ rol: 'EVALUADOR' });
    renderLogin();

    await user.type(screen.getByLabelText(/correo electrónico/i), 'eva@example.com');
    await user.type(screen.getByLabelText('Contraseña', { exact: true }), 'clave-demo');
    await user.click(screen.getByRole('button', { name: /iniciar sesión/i }));

    expect(await screen.findByRole('heading', { name: 'Panel protegido' })).toBeInTheDocument();
    expect(authService.iniciarSesion).toHaveBeenCalledWith({
      correo: 'eva@example.com',
      password: 'clave-demo',
    });
  });

  it('muestra un mensaje y no permite entrar si las credenciales son inválidas', async () => {
    const user = userEvent.setup();
    authService.iniciarSesion.mockRejectedValue(Object.assign(new Error('No autorizado'), { status: 401 }));
    renderLogin();

    await user.type(screen.getByLabelText(/correo electrónico/i), 'incorrecto@example.com');
    await user.type(screen.getByLabelText('Contraseña', { exact: true }), 'incorrecta');
    await user.click(screen.getByRole('button', { name: /iniciar sesión/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos.');
    expect(screen.queryByRole('heading', { name: 'Panel protegido' })).not.toBeInTheDocument();
  });
});
