const calendarDate = (date) => {
  const pad = (value) => String(value).padStart(2, '0');
  return `${date.getFullYear()}${pad(date.getMonth() + 1)}${pad(date.getDate())}`
    + `T${pad(date.getHours())}${pad(date.getMinutes())}00`;
};

export const googleCalendarService = {
  crearUrlEntrevista({ fecha, hora, duracionMinutos, solicitud, candidato, evaluador }) {
    const inicio = new Date(`${fecha}T${hora}:00`);
    const termino = new Date(inicio.getTime() + Number(duracionMinutos) * 60_000);
    const titulo = `Entrevista AquaChile - ${candidato.nombre || 'Candidato'} - ${solicitud.cargo}`;
    const detalles = [
      `Solicitud: SOL-${solicitud.idSolicitud}`,
      `Candidato: ${candidato.nombre || 'Sin nombre'}`,
      `Familia de cargo: ${solicitud.familiaCargo || 'Sin especificar'}`,
      `Cargo: ${solicitud.cargo || 'Sin especificar'}`,
    ].join('\n');

    const parametros = new URLSearchParams({
      action: 'TEMPLATE',
      text: titulo,
      dates: `${calendarDate(inicio)}/${calendarDate(termino)}`,
      details: detalles,
      ctz: 'America/Santiago',
    });
    const invitados = [candidato.correo, evaluador?.correo].filter(Boolean);
    if (invitados.length) parametros.set('add', invitados.join(','));

    return `https://calendar.google.com/calendar/render?${parametros.toString()}`;
  },
};
