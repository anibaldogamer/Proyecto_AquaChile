import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';

import FormularioCandidato from '../components/FormularioCandidato';
import { candidatoService, catalogoCargoService, ofertaService, postulacionPublicaService } from '../services/apiService';

vi.mock('../services/apiService', () => ({
  candidatoService: { registrar: vi.fn() },
  catalogoCargoService: { listar: vi.fn() },
  ofertaService: { listarPublicadas: vi.fn() },
  postulacionPublicaService: { registrar: vi.fn() },
}));

const oferta = {
  idOferta: 12,
  cargo: 'Técnico en Acuicultura',
  familiaCargo: 'Piscicultura y Alevinaje',
  ubicacion: 'Puerto Montt',
  modalidad: 'PRESENCIAL',
};

const catalogo = {
  'Planta de Proceso y Calidad': ['Técnico de Calidad'],
};

const renderFormulario = (modo) => render(
  <MemoryRouter><FormularioCandidato modo={modo} /></MemoryRouter>
);

afterEach(() => cleanup());

describe('FormularioCandidato', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    catalogoCargoService.listar.mockResolvedValue(catalogo);
    ofertaService.listarPublicadas.mockResolvedValue([oferta]);
    candidatoService.registrar.mockResolvedValue({});
    postulacionPublicaService.registrar.mockResolvedValue({});
  });

  it('valida los campos obligatorios antes de enviar una postulación pública', async () => {
    const user = userEvent.setup();
    renderFormulario('publico');
    await screen.findByRole('option', { name: /técnico en acuicultura/i });

    await user.click(screen.getByRole('button', { name: /enviar postulación/i }));

    expect(await screen.findAllByText('Campo requerido')).toHaveLength(3);
    expect(postulacionPublicaService.registrar).not.toHaveBeenCalled();
  });

  it('rechaza archivos que no sean PDF o DOCX', async () => {
    const user = userEvent.setup();
    const { container } = renderFormulario('publico');
    await screen.findByRole('option', { name: /técnico en acuicultura/i });
    await user.type(screen.getByPlaceholderText(/juan pérez morales/i), 'Diego Mella Prueba');
    await user.type(screen.getByPlaceholderText(/ejemplo@dominio.cl/i), 'diego@example.com');
    await user.type(screen.getByPlaceholderText(/\+56 9 1234 5678/i), '+56 9 0000 0002');
    await user.selectOptions(container.querySelector('select[name="idOferta"]'), '12');
    const archivoInvalido = new File(['no es un CV permitido'], 'curriculum.exe', { type: 'application/octet-stream' });
    fireEvent.change(container.querySelector('#cvFile'), { target: { files: [archivoInvalido] } });

    await user.click(screen.getByRole('button', { name: /enviar postulación/i }));

    expect(await screen.findByText('Solo se permiten archivos PDF o DOCX')).toBeInTheDocument();
    expect(postulacionPublicaService.registrar).not.toHaveBeenCalled();
  });

  it('envía una postulación pública con la oferta seleccionada y el CV', async () => {
    const user = userEvent.setup();
    const { container } = renderFormulario('publico');
    await screen.findByRole('option', { name: /técnico en acuicultura/i });
    await user.type(screen.getByPlaceholderText(/juan pérez morales/i), 'Diego Mella Prueba');
    await user.type(screen.getByPlaceholderText(/ejemplo@dominio.cl/i), 'diego.demo@example.com');
    await user.type(screen.getByPlaceholderText(/\+56 9 1234 5678/i), '+56 9 0000 0002');
    await user.selectOptions(container.querySelector('select[name="idOferta"]'), '12');
    fireEvent.change(container.querySelector('#cvFile'), {
      target: { files: [new File(['CV ficticio'], 'cv-prueba.pdf', { type: 'application/pdf' })] },
    });
    await user.click(screen.getByRole('button', { name: /enviar postulación/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/postulación ha sido recibida/i);
    await waitFor(() => expect(postulacionPublicaService.registrar).toHaveBeenCalledTimes(1));
    const datos = postulacionPublicaService.registrar.mock.calls[0][0];
    expect(datos.get('nombre')).toBe('Diego Mella Prueba');
    expect(datos.get('idOferta')).toBe('12');
    expect(datos.get('cvFile').name).toBe('cv-prueba.pdf');
  });

  it('registra internamente candidato, cargo, familia y CV', async () => {
    const user = userEvent.setup();
    const { container } = renderFormulario('interno');
    await screen.findByRole('option', { name: /planta de proceso y calidad/i });
    await user.type(screen.getByPlaceholderText(/juan pérez morales/i), 'Camila Rojas Prueba');
    await user.type(screen.getByPlaceholderText(/ejemplo@dominio.cl/i), 'camila.demo@example.com');
    await user.type(screen.getByPlaceholderText(/\+56 9 1234 5678/i), '+56 9 0000 0001');
    await user.selectOptions(container.querySelector('select[name="familiaCargo"]'), 'Planta de Proceso y Calidad');
    await screen.findByRole('option', { name: /técnico de calidad/i });
    await user.selectOptions(container.querySelector('select[name="cargoPostula"]'), 'Técnico de Calidad');
    fireEvent.change(container.querySelector('#cvFile'), {
      target: { files: [new File(['CV ficticio'], 'cv-interno.pdf', { type: 'application/pdf' })] },
    });
    await user.click(screen.getByRole('button', { name: /guardar candidato/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/candidato, su solicitud y su CV se han registrado/i);
    await waitFor(() => expect(candidatoService.registrar).toHaveBeenCalledTimes(1));
    const datos = candidatoService.registrar.mock.calls[0][0];
    expect(datos.get('familiaCargo')).toBe('Planta de Proceso y Calidad');
    expect(datos.get('cargo')).toBe('Técnico de Calidad');
    expect(datos.get('cvFile').name).toBe('cv-interno.pdf');
    expect(postulacionPublicaService.registrar).not.toHaveBeenCalled();
  });
});
