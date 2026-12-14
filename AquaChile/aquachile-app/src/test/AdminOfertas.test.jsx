import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';

import AdminOfertas from '../components/AdminOfertas';
import { authService, catalogoCargoService, ofertaService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  authService: { obtenerUsuario: vi.fn() },
  catalogoCargoService: { listar: vi.fn() },
  ofertaService: { listarAdmin: vi.fn(), crear: vi.fn(), actualizar: vi.fn(), cambiarPublicacion: vi.fn() },
}));

let ofertas;
const catalogo = { 'Piscicultura y Alevinaje': ['Técnico en Acuicultura'] };

const renderAdminOfertas = () => render(<MemoryRouter><AdminOfertas /></MemoryRouter>);

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe('AdminOfertas', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    ofertas = [];
    authService.obtenerUsuario.mockResolvedValue({ rol: 'ADMIN', nombre: 'Admin Prueba' });
    catalogoCargoService.listar.mockResolvedValue(catalogo);
    ofertaService.listarAdmin.mockImplementation(async () => ofertas);
    ofertaService.crear.mockImplementation(async (datos) => {
      ofertas = [{ ...datos, idOferta: 23, publicada: false }];
    });
    ofertaService.cambiarPublicacion.mockImplementation(async (idOferta, publicada) => {
      ofertas = ofertas.map((oferta) => oferta.idOferta === idOferta ? { ...oferta, publicada } : oferta);
    });
  });

  it('impide administrar ofertas a un usuario que no es administrador', async () => {
    authService.obtenerUsuario.mockResolvedValue({ rol: 'ANALISTA' });
    renderAdminOfertas();

    expect(await screen.findByRole('heading', { name: /acceso solo para administración/i })).toBeInTheDocument();
    expect(ofertaService.listarAdmin).not.toHaveBeenCalled();
  });

  it('crea una oferta como borrador y permite publicarla', async () => {
    const user = userEvent.setup();
    renderAdminOfertas();
    await screen.findByRole('heading', { name: 'Ofertas laborales' });
    await user.click(screen.getByRole('button', { name: /crear oferta/i }));

    await user.selectOptions(screen.getByLabelText(/familia o categoría/i), 'Piscicultura y Alevinaje');
    await user.selectOptions(screen.getByLabelText(/^cargo \*/i), 'Técnico en Acuicultura');
    await user.type(screen.getByLabelText(/ubicación/i), 'Puerto Montt, Los Lagos');
    await user.type(screen.getByLabelText(/descripción/i), 'Oferta de prueba para la rúbrica.');
    await user.type(screen.getByLabelText(/funciones principales/i), 'Apoyar labores de cultivo.');
    await user.type(screen.getByLabelText(/requisitos/i), 'Formación técnica relacionada.');
    await user.type(screen.getByLabelText(/beneficios/i), 'Beneficios de prueba.');
    await user.click(screen.getByRole('button', { name: /guardar borrador/i }));

    expect(await screen.findByText('Borrador')).toBeInTheDocument();
    expect(ofertaService.crear).toHaveBeenCalledWith(expect.objectContaining({
      familiaCargo: 'Piscicultura y Alevinaje',
      cargo: 'Técnico en Acuicultura',
      publicada: false,
    }));

    await user.click(screen.getByRole('button', { name: 'Publicar' }));
    await waitFor(() => expect(ofertaService.cambiarPublicacion).toHaveBeenCalledWith(23, true));
    expect(await screen.findByText('Publicada')).toBeInTheDocument();
  });

  it('edita una oferta existente y refleja el cambio confirmado por la API', async () => {
    const user = userEvent.setup();
    ofertas = [{
      idOferta: 24, cargo: 'Técnico en Acuicultura', familiaCargo: 'Piscicultura y Alevinaje',
      ubicacion: 'Puerto Montt', modalidad: 'PRESENCIAL', fechaPublicacion: '2026-12-01',
      cupos: 2, descripcion: 'Descripción existente.', funciones: 'Funciones existentes.',
      requisitos: 'Requisitos existentes.', beneficios: 'Beneficios existentes.',
      rentaMinima: 900000, rentaMaxima: 1200000, publicada: false,
    }];
    ofertaService.actualizar.mockImplementation(async (_id, data) => {
      ofertas = [{ ...data, idOferta: 24, publicada: false }];
    });
    renderAdminOfertas();
    await screen.findByRole('heading', { name: 'Ofertas laborales' });
    await user.click(await screen.findByRole('button', { name: 'Editar' }));
    expect(screen.getByRole('heading', { name: 'Editar oferta' })).toBeInTheDocument();
    await user.clear(screen.getByLabelText(/ubicación/i));
    await user.type(screen.getByLabelText(/ubicación/i), 'Quellón, Los Lagos');
    await user.click(screen.getByRole('button', { name: /guardar borrador/i }));
    await waitFor(() => expect(ofertaService.actualizar).toHaveBeenCalledWith(24, expect.objectContaining({
      ubicacion: 'Quellón, Los Lagos', cupos: 2, rentaMinima: 900000, rentaMaxima: 1200000,
    })));
    expect(await screen.findByRole('status')).toHaveTextContent('Oferta actualizada.');
  });

  it('muestra un error cuando falla el cambio de publicación', async () => {
    const user = userEvent.setup();
    ofertas = [{
      idOferta: 25, cargo: 'Técnico en Acuicultura', familiaCargo: 'Piscicultura y Alevinaje',
      ubicacion: 'Puerto Montt', modalidad: 'PRESENCIAL', fechaPublicacion: '2026-12-01',
      cupos: 1, rentaMinima: null, rentaMaxima: null, publicada: false,
    }];
    ofertaService.cambiarPublicacion.mockRejectedValue(new Error('No se pudo publicar'));
    renderAdminOfertas();
    await user.click(await screen.findByRole('button', { name: 'Publicar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo publicar');
  });
});
