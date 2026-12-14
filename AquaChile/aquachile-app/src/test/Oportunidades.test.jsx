import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';

import Oportunidades from '../components/Oportunidades';
import { ofertaService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  ofertaService: { listarPublicadas: vi.fn() },
}));

const ofertas = [
  {
    idOferta: 12,
    cargo: 'Técnico en Acuicultura',
    familiaCargo: 'Piscicultura y Alevinaje',
    ubicacion: 'Puerto Montt',
    modalidad: 'PRESENCIAL',
    fechaPublicacion: '2026-11-29',
    cupos: 1,
    descripcion: 'Oferta ficticia para pruebas.',
    funciones: 'Apoyar labores de cultivo.',
    requisitos: 'Formación técnica.',
    beneficios: 'Beneficios de prueba.',
    rentaMinima: 900000,
    rentaMaxima: 1200000,
  },
  {
    idOferta: 13,
    cargo: 'Técnico de Calidad',
    familiaCargo: 'Planta de Proceso y Calidad',
    ubicacion: 'Quellón',
    modalidad: 'PRESENCIAL',
    fechaPublicacion: '2026-11-29',
    cupos: 1,
    descripcion: 'Otra oferta ficticia.',
    funciones: 'Revisar registros de calidad.',
    requisitos: 'Experiencia en calidad.',
    beneficios: 'Beneficios de prueba.',
    rentaMinima: null,
    rentaMaxima: null,
  },
];

function RutaActual() {
  const location = useLocation();
  return <output aria-label="Ruta actual">{location.pathname}{location.search}</output>;
}

afterEach(() => cleanup());

describe('Oportunidades', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    ofertaService.listarPublicadas.mockResolvedValue(ofertas);
  });

  it('permite buscar, filtrar y revisar el detalle de ofertas publicadas', async () => {
    const user = userEvent.setup();
    render(<MemoryRouter><Oportunidades /></MemoryRouter>);
    expect(await screen.findByRole('heading', { name: 'Técnico en Acuicultura' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Técnico de Calidad' })).toBeInTheDocument();

    await user.type(screen.getByPlaceholderText(/cargo, área o ubicación/i), 'Puerto Montt');
    expect(screen.getByRole('heading', { name: 'Técnico en Acuicultura' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Técnico de Calidad' })).not.toBeInTheDocument();

    await user.clear(screen.getByPlaceholderText(/cargo, área o ubicación/i));
    await user.selectOptions(screen.getByLabelText(/familia de cargo/i), 'Planta de Proceso y Calidad');
    expect(screen.getByRole('heading', { name: 'Técnico de Calidad' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Técnico en Acuicultura' })).not.toBeInTheDocument();

    const card = screen.getByRole('article');
    await user.click(within(card).getByRole('button', { name: /ver detalles/i }));
    expect(within(card).getByText('Revisar registros de calidad.')).toBeInTheDocument();
  });

  it('envía a la postulación pública correspondiente a la oferta elegida', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/oportunidades']}>
        <Routes>
          <Route path="/oportunidades" element={<Oportunidades />} />
          <Route path="/postulacion" element={<h1>Formulario público</h1>} />
        </Routes>
        <RutaActual />
      </MemoryRouter>
    );
    const heading = await screen.findByRole('heading', { name: 'Técnico en Acuicultura' });
    const card = heading.closest('article');
    await user.click(within(card).getByRole('button', { name: /postular a esta oferta/i }));

    expect(await screen.findByRole('heading', { name: 'Formulario público' })).toBeInTheDocument();
    expect(screen.getByLabelText('Ruta actual')).toHaveTextContent('/postulacion?ofertaId=12');
  });

  it('presenta el estado vacío y el rango salarial cuando solo se informa un extremo', async () => {
    const user = userEvent.setup();
    ofertaService.listarPublicadas.mockResolvedValue([{
      ...ofertas[0], rentaMinima: null, rentaMaxima: 1250000,
    }]);
    render(<MemoryRouter><Oportunidades /></MemoryRouter>);
    const heading = await screen.findByRole('heading', { name: 'Técnico en Acuicultura' });
    const card = heading.closest('article');
    await user.click(within(card).getByRole('button', { name: /ver detalles/i }));
    expect(within(card).getByText('$1.250.000')).toBeInTheDocument();
    await user.type(screen.getByPlaceholderText(/cargo, área o ubicación/i), 'No existe');
    expect(screen.getByText(/no hay ofertas disponibles/i)).toBeInTheDocument();
  });

  it('muestra el error de carga cuando la API de ofertas falla', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    ofertaService.listarPublicadas.mockRejectedValue(new Error('Servicio no disponible'));
    render(<MemoryRouter><Oportunidades /></MemoryRouter>);
    expect(await screen.findByRole('alert')).toHaveTextContent('Servicio no disponible');
    expect(consoleError).not.toHaveBeenCalled();
  });
});
