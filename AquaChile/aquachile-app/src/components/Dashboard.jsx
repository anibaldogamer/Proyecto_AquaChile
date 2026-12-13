import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authService, candidatoService, postulacionPublicaService, solicitudService } from '../services/apiService';
import { googleCalendarService } from '../services/googleCalendarService';
import LogoNavegacion from './LogoNavegacion';

import './Dashboard.css';

export default function DashboardAquaChile({ onNavigateToForm }) {
  const navigate = useNavigate();

  const [solicitudes, setSolicitudes] = useState([]);
  const [usuario, setUsuario] = useState(null);
  const [indicadoresJefatura, setIndicadoresJefatura] = useState(null);
  const [cargandoIndicadoresJefatura, setCargandoIndicadoresJefatura] = useState(false);
  const [errorIndicadoresJefatura, setErrorIndicadoresJefatura] = useState('');
  const [actualizandoEstado, setActualizandoEstado] = useState(null);
  const [errorEstado, setErrorEstado] = useState('');
  const [estadisticasPublicas, setEstadisticasPublicas] = useState(null);
  const [cargandoPublicas, setCargandoPublicas] = useState(true);
  const [errorPublicas, setErrorPublicas] = useState('');
  const [postulacionesPublicas, setPostulacionesPublicas] = useState([]);
  const [paginaPublicas, setPaginaPublicas] = useState(0);
  const [totalPaginasPublicas, setTotalPaginasPublicas] = useState(0);
  const [totalElementosPublicas, setTotalElementosPublicas] = useState(0);
  const [cargandoListaPublicas, setCargandoListaPublicas] = useState(true);
  const [errorListaPublicas, setErrorListaPublicas] = useState('');
  const [revisionPendiente, setRevisionPendiente] = useState(null);
  const [comentarioRevision, setComentarioRevision] = useState('');
  const [procesandoRevision, setProcesandoRevision] = useState(false);
  const [errorRevision, setErrorRevision] = useState('');
  const [mensajeRevision, setMensajeRevision] = useState('');
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedFamilia, setSelectedFamilia] = useState('');
  const [selectedEstado, setSelectedEstado] = useState('');
  const [mostrarFinalizadas, setMostrarFinalizadas] = useState(false);
  const [vistaSolicitudes, setVistaSolicitudes] = useState('kanban');
  const [columnasKanbanExpandidas, setColumnasKanbanExpandidas] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [cerrandoSesion, setCerrandoSesion] = useState(false);

  // Estados para desplegar la información del candidato
  const [solicitudExpandida, setSolicitudExpandida] = useState(null);
  const [detalleCandidato, setDetalleCandidato] = useState(null);
  const [cargandoDetalle, setCargandoDetalle] = useState(false);
  const [errorDetalle, setErrorDetalle] = useState('');
  const [historialEvaluaciones, setHistorialEvaluaciones] = useState([]);
  const [cargandoHistorial, setCargandoHistorial] = useState(false);
  const [errorHistorial, setErrorHistorial] = useState('');
  const [cambioPendiente, setCambioPendiente] = useState(null);
  const [comentarioEvaluador, setComentarioEvaluador] = useState('');
  const [resultadoSeleccion, setResultadoSeleccion] = useState('');
  const [procesandoCambio, setProcesandoCambio] = useState(false);
  const [resultadoCambio, setResultadoCambio] = useState(null);
  const [generandoFeedbackId, setGenerandoFeedbackId] = useState(null);
  const [entrevistaPendiente, setEntrevistaPendiente] = useState(null);
  const [fechaEntrevista, setFechaEntrevista] = useState('');
  const [horaEntrevista, setHoraEntrevista] = useState('10:00');
  const [duracionEntrevista, setDuracionEntrevista] = useState('45');

  const puedeRevisarPostulaciones = usuario?.rol === 'ADMIN'
    || String(usuario?.rol || '').toUpperCase().includes('ANALISTA');
  const esAdmin = usuario?.rol === 'ADMIN';

  useEffect(() => {
    const cargarSolicitudes = async () => {
      try {
        setLoading(true);
        setError('');

        const data = await solicitudService.listar();

        if (!Array.isArray(data)) {
          throw new Error('La API no devolvió una lista de solicitudes.');
        }

        setSolicitudes(data);
      } catch (err) {
        console.error('Error al cargar solicitudes:', err);
        setError('No fue posible cargar las solicitudes. Comprueba que el servidor esté funcionando.');
      } finally {
        setLoading(false);
      }
    };

    cargarSolicitudes();
  }, []);



    useEffect(() => {
    const cargarUsuario = async () => {
      try {
        const data = await authService.obtenerUsuario();
        setUsuario(data);
      } catch (err) {
        console.error('Error al cargar usuario:', err);
      }
    };

    cargarUsuario();
  }, []);

  useEffect(() => {
    if (!esAdmin) return undefined;
    let vigente = true;
    const cargarIndicadores = async () => {
      try {
        setCargandoIndicadoresJefatura(true);
        setErrorIndicadoresJefatura('');
        const data = await solicitudService.indicadoresJefatura();
        if (vigente) setIndicadoresJefatura(data);
      } catch (err) {
        if (vigente) setErrorIndicadoresJefatura(err.message || 'No fue posible cargar los indicadores de jefatura.');
      } finally {
        if (vigente) setCargandoIndicadoresJefatura(false);
      }
    };
    cargarIndicadores();
    return () => { vigente = false; };
  }, [esAdmin]);

  useEffect(() => {
    const cargarEstadisticasPublicas = async () => {
      if (!usuario) return;
      if (!puedeRevisarPostulaciones) {
        setCargandoPublicas(false);
        return;
      }
      try {
        setCargandoPublicas(true);
        setErrorPublicas('');

        const data = await postulacionPublicaService.estadisticas();
        setEstadisticasPublicas(data);
      } catch (err) {
        console.error('Error al cargar estadísticas de postulaciones públicas:', err);
        setErrorPublicas('No fue posible cargar las estadísticas de postulaciones externas.');
      } finally {
        setCargandoPublicas(false);
      }
    };

    cargarEstadisticasPublicas();
  }, [usuario, puedeRevisarPostulaciones]);

  useEffect(() => {
    const cargarPostulacionesPublicas = async () => {
      if (!usuario) return;
      if (!puedeRevisarPostulaciones) {
        setCargandoListaPublicas(false);
        return;
      }
      try {
        setCargandoListaPublicas(true);
        setErrorListaPublicas('');
        const data = await postulacionPublicaService.listar(paginaPublicas);
        setPostulacionesPublicas(Array.isArray(data?.elementos) ? data.elementos : []);
        setTotalPaginasPublicas(data?.totalPaginas ?? 0);
        setTotalElementosPublicas(data?.totalElementos ?? 0);
      } catch (err) {
        console.error('Error al cargar postulaciones externas:', err);
        setErrorListaPublicas('No fue posible cargar las postulaciones externas.');
      } finally {
        setCargandoListaPublicas(false);
      }
    };
    cargarPostulacionesPublicas();
  }, [paginaPublicas, usuario, puedeRevisarPostulaciones]);

  const abrirRevisionPostulacion = (postulacion, decision) => {
    setRevisionPendiente({ postulacion, decision });
    setComentarioRevision('');
    setErrorRevision('');
    setMensajeRevision('');
  };

  const guardarRevisionPostulacion = async () => {
    if (!revisionPendiente || procesandoRevision) return;
    const { postulacion, decision } = revisionPendiente;
    try {
      setProcesandoRevision(true);
      setErrorRevision('');
      const resultado = await postulacionPublicaService.revisar(postulacion.id, {
        decision,
        comentario: comentarioRevision.trim() || null,
      });
      setPostulacionesPublicas((actuales) => actuales.filter((item) => item.id !== postulacion.id));
      setTotalElementosPublicas((total) => Math.max(0, total - 1));
      setRevisionPendiente(null);
      setComentarioRevision('');
      setMensajeRevision(decision === 'ACEPTADA'
        ? 'Postulación aceptada y agregada a las solicitudes activas.'
        : 'Postulación rechazada y retirada de la bandeja de pendientes.');

      const [listaResult, estadisticasResult, solicitudesResult] = await Promise.allSettled([
        postulacionPublicaService.listar(paginaPublicas),
        postulacionPublicaService.estadisticas(),
        resultado.idSolicitud ? solicitudService.listar() : Promise.resolve(null),
      ]);
      if (listaResult.status === 'fulfilled') {
        const paginaActualizada = listaResult.value;
        setTotalPaginasPublicas(paginaActualizada?.totalPaginas ?? 0);
        setTotalElementosPublicas(paginaActualizada?.totalElementos ?? 0);
        if (paginaPublicas > 0 && paginaPublicas >= (paginaActualizada?.totalPaginas ?? 0)) {
          setPaginaPublicas(Math.max(0, (paginaActualizada?.totalPaginas ?? 1) - 1));
        } else {
          setPostulacionesPublicas(Array.isArray(paginaActualizada?.elementos) ? paginaActualizada.elementos : []);
        }
      }
      if (estadisticasResult.status === 'fulfilled') setEstadisticasPublicas(estadisticasResult.value);
      if (solicitudesResult.status === 'fulfilled' && Array.isArray(solicitudesResult.value)) {
        setSolicitudes(solicitudesResult.value);
      }
    } catch (err) {
      setErrorRevision(err.message || 'No fue posible guardar la revisión.');
    } finally {
      setProcesandoRevision(false);
    }
  };

  const solicitarCambioEstado = (idSolicitud, nuevoEstado, estadoAnterior) => {
    if (nuevoEstado === estadoAnterior) return;
    setCambioPendiente({ idSolicitud, nuevoEstado, estadoAnterior });
    setComentarioEvaluador('');
    setResultadoSeleccion('');
    setResultadoCambio(null);
    setErrorEstado('');
  };

  const guardarCambioEstado = async () => {
    if (!cambioPendiente || !comentarioEvaluador.trim()
      || (cambioPendiente.nuevoEstado === 'Finalizada' && !resultadoSeleccion)) return;
    const { idSolicitud, nuevoEstado } = cambioPendiente;
    try {
      setActualizandoEstado(idSolicitud);
      setProcesandoCambio(true);
      setErrorEstado('');

      const data = await solicitudService.cambiarEstado(idSolicitud, {
        estado: nuevoEstado,
        comentarioEvaluador: comentarioEvaluador.trim(),
        resultadoSeleccion: nuevoEstado === 'Finalizada' ? resultadoSeleccion : null,
      });

      setSolicitudes((actuales) =>
        actuales.map((item) =>
          item.idSolicitud === idSolicitud
            ? { ...item, estado: nuevoEstado, resultadoSeleccion: nuevoEstado === 'Finalizada' ? resultadoSeleccion : null }
            : item
        )
      );

      const registro = {
        id: data.idLog,
        estadoAnterior: cambioPendiente.estadoAnterior,
        estadoNuevo: nuevoEstado,
        comentarioEvaluador: comentarioEvaluador.trim(),
        estadoAnalisisIa: 'ANALIZANDO',
        puntuacionIa: null,
        resultadoIa: null,
      };
      setHistorialEvaluaciones((actuales) => [registro, ...actuales]);
      setResultadoCambio({ estadoAnalisisIa: 'ANALIZANDO', resultadoIa: null, idLog: data.idLog });

      try {
        const analysis = await solicitudService.generarFeedbackIa(idSolicitud, data.idLog);
        setResultadoCambio(analysis);
        setHistorialEvaluaciones((actuales) => actuales.map((entry) =>
          entry.id === data.idLog ? { ...entry, ...analysis, estadoAnalisisIa: analysis.estadoAnalisisIa,
            puntuacionIa: analysis.puntuacionIa, resultadoIa: analysis.resultadoIa } : entry
        ));
      } catch (analysisError) {
        setErrorEstado(analysisError.message);
        setResultadoCambio({ estadoAnalisisIa: 'ERROR', idLog: data.idLog, resultadoIa: { mensaje: analysisError.message } });
      }
    } catch (err) {
      console.error('Error al actualizar estado:', err);
      setErrorEstado(err.message);
    } finally {
      setActualizandoEstado(null);
      setProcesandoCambio(false);
    }
  };

  const generarFeedbackNuevamente = async (idSolicitud, idLog) => {
    try {
      setGenerandoFeedbackId(idLog);
      setErrorHistorial('');
      const data = await solicitudService.generarFeedbackIa(idSolicitud, idLog);
      setHistorialEvaluaciones((actuales) => actuales.map((entry) =>
        entry.id === idLog ? { ...entry, ...data, estadoAnalisisIa: data.estadoAnalisisIa,
          puntuacionIa: data.puntuacionIa, resultadoIa: data.resultadoIa } : entry
      ));
    } catch (err) {
      setErrorHistorial(err.message);
    } finally {
      setGenerandoFeedbackId(null);
    }
  };

  const reintentarFeedbackModal = async () => {
    if (!cambioPendiente || !resultadoCambio?.idLog) return;
    try {
      setProcesandoCambio(true);
      setErrorEstado('');
      setResultadoCambio({ ...resultadoCambio, estadoAnalisisIa: 'ANALIZANDO' });
      const data = await solicitudService.generarFeedbackIa(
        cambioPendiente.idSolicitud, resultadoCambio.idLog
      );
      setResultadoCambio(data);
      setHistorialEvaluaciones((actuales) => actuales.map((entry) =>
        entry.id === data.idLog ? { ...entry, ...data, estadoAnalisisIa: data.estadoAnalisisIa,
          puntuacionIa: data.puntuacionIa, resultadoIa: data.resultadoIa } : entry
      ));
    } catch (err) {
      setErrorEstado(err.message);
      setResultadoCambio((actual) => ({ ...actual, estadoAnalisisIa: 'ERROR',
        resultadoIa: { mensaje: err.message } }));
    } finally {
      setProcesandoCambio(false);
    }
  };

  const handleLogout = async () => {
    try {
      setCerrandoSesion(true);

      await authService.cerrarSesion();

      navigate('/login', { replace: true });
    } catch (err) {
      console.error('Error al cerrar sesión:', err);
      setError('No fue posible cerrar la sesión. Inténtalo nuevamente.');
    } finally {
      setCerrandoSesion(false);
    }
  };






  // Abrir o cerrar la información de un candidato
  const desplegarCandidato = async (idCandidato, idSolicitud) => {
    if (solicitudExpandida === idSolicitud) {
      setSolicitudExpandida(null);
      setDetalleCandidato(null);
      setErrorDetalle('');
      setHistorialEvaluaciones([]);
      setErrorHistorial('');
      return;
    }

    setSolicitudExpandida(idSolicitud);
    setDetalleCandidato(null);
    setErrorDetalle('');
    setHistorialEvaluaciones([]);
    setErrorHistorial('');

    try {
      setCargandoDetalle(true);

      setCargandoHistorial(true);
      const [candidate, history] = await Promise.all([
        candidatoService.obtener(idCandidato),
        solicitudService.historialEvaluaciones(idSolicitud),
      ]);
      setDetalleCandidato(candidate);
      setHistorialEvaluaciones(history);
    } catch (err) {
      console.error('Error al cargar candidato:', err);
      setErrorDetalle('No fue posible cargar la información del candidato.');
    } finally {
      setCargandoDetalle(false);
      setCargandoHistorial(false);
    }
  };

  const familias = useMemo(() => {
    return [
      ...new Set(
        solicitudes
          .map((item) => item.familiaCargo)
          .filter(Boolean)
      ),
    ].sort();
  }, [solicitudes]);

  const solicitudesFiltradas = useMemo(() => {
    const termino = searchTerm.trim().toLowerCase();

    return solicitudes.filter((item) => {
      const coincideVista = mostrarFinalizadas
        ? item.estado === 'Finalizada'
        : item.estado !== 'Finalizada';
      const coincideBusqueda = [
        item.idSolicitud,
        item.nombreCandidato,
        item.cargo,
        item.familiaCargo,
      ].some((valor) =>
        String(valor ?? '').toLowerCase().includes(termino)
      );

      const coincideFamilia =
        !selectedFamilia || item.familiaCargo === selectedFamilia;

      const coincideEstado =
        !selectedEstado || item.estado === selectedEstado;

      return coincideVista && coincideBusqueda && coincideFamilia && coincideEstado;
    });
  }, [solicitudes, searchTerm, selectedFamilia, selectedEstado, mostrarFinalizadas]);

  const solicitudesKanban = useMemo(() => {
    const termino = searchTerm.trim().toLowerCase();
    return solicitudes.filter((item) => {
      const coincideBusqueda = [item.idSolicitud, item.nombreCandidato, item.cargo, item.familiaCargo]
        .some((valor) => String(valor ?? '').toLowerCase().includes(termino));
      const coincideFamilia = !selectedFamilia || item.familiaCargo === selectedFamilia;
      const coincideEstado = !selectedEstado || item.estado === selectedEstado;
      return coincideBusqueda && coincideFamilia && coincideEstado;
    });
  }, [solicitudes, searchTerm, selectedFamilia, selectedEstado]);

  const totalSolicitudes = solicitudes.length;

  const pendientes = solicitudes.filter(
    (item) => item.estado === 'Pendiente'
  ).length;

  const enProceso = solicitudes.filter(
    (item) => item.estado === 'En proceso'
  ).length;

  const finalizadas = solicitudes.filter(
    (item) => item.estado === 'Finalizada'
  ).length;
  const maxCargaEvaluador = Math.max(1, ...(indicadoresJefatura?.cargaPorEvaluador || [])
    .map((item) => item.solicitudesActivas));

  const distribucionFamilias = useMemo(() => {
    const conteo = {};

    solicitudes.forEach((item) => {
      const familia = item.familiaCargo || 'Sin familia';
      conteo[familia] = (conteo[familia] || 0) + 1;
    });

    return Object.entries(conteo).sort((a, b) => b[1] - a[1]);
  }, [solicitudes]);

  const formatearFecha = (fecha) => {
    if (!fecha) return '—';

    const fechaTexto = String(fecha).slice(0, 10);
    const partes = fechaTexto.split('-');

    if (partes.length === 3) {
      return `${partes[2]}/${partes[1]}/${partes[0]}`;
    }

    return fechaTexto;
  };

  const abrirAgendaEntrevista = (solicitud) => {
    const ahora = new Date();
    const hoy = new Date(ahora.getTime() - ahora.getTimezoneOffset() * 60_000)
      .toISOString().slice(0, 10);
    setEntrevistaPendiente({ solicitud, candidato: detalleCandidato });
    setFechaEntrevista(hoy);
    setHoraEntrevista('10:00');
    setDuracionEntrevista('45');
  };

  const guardarEntrevistaEnCalendar = (event) => {
    event.preventDefault();
    if (!entrevistaPendiente || !fechaEntrevista || !horaEntrevista) return;
    const url = googleCalendarService.crearUrlEntrevista({
      fecha: fechaEntrevista,
      hora: horaEntrevista,
      duracionMinutos: duracionEntrevista,
      solicitud: entrevistaPendiente.solicitud,
      candidato: entrevistaPendiente.candidato,
      evaluador: usuario,
    });
    window.open(url, '_blank', 'noopener,noreferrer');
    setEntrevistaPendiente(null);
  };

  const getBadgeStyle = (estado) => {
    switch (estado) {
      case 'Finalizada':
        return 'status-finished';
      case 'En proceso':
        return 'status-progress';
      case 'Pendiente':
        return 'status-pending';
      default:
        return 'status-default';
    }
  };

  const limpiarFiltros = () => {
    setSearchTerm('');
    setSelectedFamilia('');
    setSelectedEstado('');
  };

  const renderResultadoIa = (resultado, puntuacion) => {
    if (!resultado) return null;
    const nota = puntuacion || resultado.notaFinal;
    return (
      <div className="ai-feedback-card">
        {nota ? (
          <div className="ai-feedback-score">
            <span>Nota sugerida</span>
            <strong>{Number(nota).toLocaleString('es-CL', { minimumFractionDigits: 1, maximumFractionDigits: 1 })} / 7,0</strong>
          </div>
        ) : null}
        {resultado.mensaje && <p className="ai-feedback-message">{resultado.mensaje}</p>}
        {resultado.feedback && <p>{resultado.feedback}</p>}
        {(resultado.notaExperiencia || resultado.notaCompetencias || resultado.notaEntrevista) && (
          <div className="ai-score-breakdown">
            <div><span>Experiencia y ajuste</span><strong>{resultado.notaExperiencia || '—'} / 7,0</strong></div>
            <div><span>Competencias del CV</span><strong>{resultado.notaCompetencias || '—'} / 7,0</strong></div>
            <div><span>Evidencia de entrevista</span><strong>{resultado.notaEntrevista || '—'} / 7,0</strong></div>
          </div>
        )}
        {resultado.experienciaRelacionada && <p><strong>Experiencia relacionada:</strong> {resultado.experienciaRelacionada}</p>}
        {resultado.cargoAlternativo && <p><strong>Cargo alternativo sugerido:</strong> {resultado.cargoAlternativo}</p>}
        {resultado.ponderacion && (
          <p className="ai-feedback-weights">
            Rúbrica: experiencia {resultado.ponderacion.experiencia}%, competencias {resultado.ponderacion.competencias}%, entrevista {resultado.ponderacion.entrevista}%.
          </p>
        )}
        {Array.isArray(resultado.fortalezas) && resultado.fortalezas.length > 0 && (
          <div><strong>Fortalezas con evidencia</strong><ul>{resultado.fortalezas.map((entry, index) => <li key={`strength-${index}`}>{entry}</li>)}</ul></div>
        )}
        {Array.isArray(resultado.brechas) && resultado.brechas.length > 0 && (
          <div><strong>Brechas observadas</strong><ul>{resultado.brechas.map((entry, index) => <li key={`gap-${index}`}>{entry}</li>)}</ul></div>
        )}
        {Array.isArray(resultado.evidencias) && resultado.evidencias.length > 0 && (
          <details className="ai-evidence-details">
            <summary>Ver evidencia usada para la nota</summary>
            <ul>{resultado.evidencias.map((entry, index) => (
              <li key={`evidence-${index}`}><strong>{entry.criterio} ({entry.fuente}):</strong> {entry.detalle}</li>
            ))}</ul>
          </details>
        )}
      </div>
    );
  };

  return (
    <div className="dashboard">

      {/* ENCABEZADO */}
      <header className="dashboard-header">
        <div className="dashboard-header-inner">

          <div className="dashboard-brand">
            <LogoNavegacion imageClassName="dashboard-logo" tieneSesion />

            <div className="dashboard-brand-divider" />

            <span className="dashboard-module">
              Módulo de Reclutamiento y Selección
            </span>
          </div>

          <div className="dashboard-user">
            <span className="dashboard-user-name">
            Usuario: {usuario?.nombre || 'Cargando usuario...'}
            </span>

            <button
              type="button"
              className="dashboard-logout"
              onClick={handleLogout}
              disabled={cerrandoSesion}
            >
              {cerrandoSesion ? 'Cerrando...' : 'Cerrar sesión'}
            </button>
          </div>

        </div>
      </header>

      <main className="dashboard-main">

        {/* TÍTULO Y ACCIÓN PRINCIPAL */}
        <section className="dashboard-heading">

          <div>
            <h1>Panel de Control de Selección</h1>
            <p>
              Gestión centralizada de postulaciones y evaluaciones psicolaborales.
            </p>
          </div>

          <div className="dashboard-heading-actions">
            {usuario?.rol === 'ADMIN' && (
              <button type="button" className="dashboard-primary-button"
                onClick={() => navigate('/admin/ofertas')}>
                Administrar ofertas
              </button>
            )}
            <button type="button"
              className={usuario?.rol === 'ADMIN' ? 'dashboard-secondary-button' : 'dashboard-primary-button'}
              onClick={onNavigateToForm}>
              + Registrar Nuevo Candidato
            </button>
          </div>

        </section>

        {error && (
          <div className="dashboard-error" role="alert">
            <span>{error}</span>
            <button
              type="button"
              onClick={() => window.location.reload()}
            >
              Volver a intentar
            </button>
          </div>
        )}

        {errorEstado && (
          <div className="dashboard-error" role="alert">
            {errorEstado}
          </div>
        )}

        {/* INDICADORES */}
        <section className="dashboard-stats">

          <article className="stat-card stat-total">
            <span className="stat-label">TOTAL DE SOLICITUDES</span>
            <strong>{loading ? '—' : totalSolicitudes}</strong>
            <p>Registros obtenidos desde la API</p>
          </article>

          <article className="stat-card stat-pending">
            <span className="stat-label">PENDIENTES</span>
            <strong>{loading ? '—' : pendientes}</strong>
            <p>Solicitudes por gestionar</p>
          </article>

          <article className="stat-card stat-progress">
            <span className="stat-label">EN PROCESO</span>
            <strong>{loading ? '—' : enProceso}</strong>
            <p>Solicitudes en evaluación</p>
          </article>

          <article className="stat-card stat-finished">
            <span className="stat-label">FINALIZADAS</span>
            <strong>{loading ? '—' : finalizadas}</strong>
            <p>Solicitudes finalizadas</p>
          </article>

        </section>

        {esAdmin && <section className="dashboard-management-insights" aria-labelledby="management-insights-title">
          <div className="management-insights-heading">
            <div>
              <h2 id="management-insights-title">INDICADORES DE JEFATURA</h2>
              <p>Seguimiento de atrasos y carga activa de evaluadores. Vista de solo lectura.</p>
            </div>
            {errorIndicadoresJefatura && <span className="management-insights-error" role="alert">No se pudieron cargar todos los indicadores: {errorIndicadoresJefatura}</span>}
          </div>
          <div className="management-insights-grid">
            <article className="management-metric-card management-metric-overdue">
              <span>Solicitudes atrasadas</span>
              <strong>{cargandoIndicadoresJefatura ? '—' : indicadoresJefatura?.solicitudesAtrasadas ?? '—'}</strong>
              <p>Activas con más de {indicadoresJefatura?.diasParaAtraso ?? 7} días corridos desde su ingreso.</p>
            </article>
            <article className="management-metric-card">
              <span>Sin evaluador registrado</span>
              <strong>{cargandoIndicadoresJefatura ? '—' : indicadoresJefatura?.solicitudesSinEvaluador ?? '—'}</strong>
              <p>Solicitudes activas sin actividad registrada de un evaluador.</p>
            </article>
            <section className="management-workload-card" aria-labelledby="evaluator-workload-title">
              <div className="management-workload-heading">
                <h3 id="evaluator-workload-title">Carga activa por evaluador</h3>
                <span>Solicitudes abiertas</span>
              </div>
              <p className="management-workload-note">Se atribuye cada solicitud al último evaluador que registró actividad en su bitácora.</p>
              {cargandoIndicadoresJefatura ? <p className="management-workload-empty">Cargando carga de trabajo…</p>
                : (indicadoresJefatura?.cargaPorEvaluador || []).length === 0
                  ? <p className="management-workload-empty">No hay solicitudes activas con evaluador registrado.</p>
                  : <div className="management-workload-list">
                    {indicadoresJefatura.cargaPorEvaluador.map((item) => (
                      <div className="management-workload-row" key={item.nombreEvaluador}>
                        <div className="management-workload-label"><strong>{item.nombreEvaluador}</strong><span>{item.solicitudesActivas}</span></div>
                        <div className="management-workload-track" role="progressbar" aria-label={`Solicitudes activas de ${item.nombreEvaluador}`}
                          aria-valuemin="0" aria-valuemax={maxCargaEvaluador} aria-valuenow={item.solicitudesActivas}>
                          <span style={{ width: `${(item.solicitudesActivas / maxCargaEvaluador) * 100}%` }} />
                        </div>
                      </div>
                    ))}
                  </div>}
            </section>
          </div>
        </section>}

        {/* POSTULACIONES EXTERNAS */}
        {puedeRevisarPostulaciones && <section className="dashboard-public-applications">
          <div className="dashboard-public-heading">
            <h2>POSTULACIONES EXTERNAS</h2>
            <p>Postulaciones recibidas mediante el formulario público.</p>
          </div>

          <div className="dashboard-public-metrics">
            <article className="dashboard-public-metric">
              <span>TOTAL RECIBIDAS</span>
              <strong>{cargandoPublicas ? '—' : estadisticasPublicas?.total ?? 0}</strong>
            </article>

            <article className="dashboard-public-metric pending">
              <span>PENDIENTES DE REVISIÓN</span>
              <strong>{cargandoPublicas ? '—' : estadisticasPublicas?.pendientes ?? 0}</strong>
            </article>
          </div>

          {errorPublicas && (
            <p className="dashboard-public-error" role="alert">
              {errorPublicas}
            </p>
          )}

          <div className="dashboard-public-list-heading">
            <div>
              <h3>Postulaciones pendientes de revisión</h3>
              <p>{totalElementosPublicas} postulaciones pendientes, ordenadas desde la más reciente.</p>
            </div>
          </div>

          {errorListaPublicas && <p className="dashboard-public-error" role="alert">{errorListaPublicas}</p>}
          {mensajeRevision && <p className="dashboard-public-review-message" role="status">{mensajeRevision}</p>}

          <div className="table-responsive dashboard-public-table-wrap">
            <table className="table dashboard-table mb-0">
              <thead>
                <tr>
                  <th>POSTULANTE</th>
                  <th>FAMILIA / CARGO</th>
                  <th>FECHA</th>
                  <th>ESTADO</th>
                  <th>CV</th>
                  <th>REVISIÓN</th>
                </tr>
              </thead>
              <tbody>
                {cargandoListaPublicas && <tr><td colSpan="6" className="table-message">Cargando postulaciones...</td></tr>}
                {!cargandoListaPublicas && !errorListaPublicas && postulacionesPublicas.length === 0 && (
                  <tr><td colSpan="6" className="table-message">No quedan postulaciones pendientes de revisión.</td></tr>
                )}
                {!cargandoListaPublicas && postulacionesPublicas.map((postulacion) => (
                  <tr key={postulacion.id}>
                    <td><strong>{postulacion.nombre || 'Sin nombre'}</strong><br /><span className="external-applicant-contact">{postulacion.correo}{postulacion.telefono ? ` · ${postulacion.telefono}` : ''}</span></td>
                    <td>{postulacion.familiaCargo || '—'}<br /><span className="external-applicant-contact">{postulacion.cargo || 'Cargo no especificado'}</span></td>
                    <td>{formatearFecha(postulacion.fechaPostulacion)}</td>
                    <td><span className="external-application-status">{postulacion.estado || 'Pendiente'}</span></td>
                    <td>{postulacion.tieneCv ? <a className="external-cv-link" href={postulacionPublicaService.urlCv(postulacion.id)} target="_blank" rel="noreferrer">Ver CV ↗</a> : 'Sin CV'}</td>
                    <td className="external-review-actions">
                      <button type="button" className="external-review-button accept"
                        disabled={procesandoRevision} onClick={() => abrirRevisionPostulacion(postulacion, 'ACEPTADA')}>Aceptar</button>
                      <button type="button" className="external-review-button reject"
                        disabled={procesandoRevision} onClick={() => abrirRevisionPostulacion(postulacion, 'RECHAZADA')}>Rechazar</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {!cargandoListaPublicas && totalPaginasPublicas > 1 && (
            <div className="dashboard-public-pagination">
              <button type="button" className="dashboard-secondary-button" onClick={() => setPaginaPublicas((page) => Math.max(0, page - 1))} disabled={paginaPublicas === 0}>Anterior</button>
              <span>Página {paginaPublicas + 1} de {totalPaginasPublicas}</span>
              <button type="button" className="dashboard-secondary-button" onClick={() => setPaginaPublicas((page) => Math.min(totalPaginasPublicas - 1, page + 1))} disabled={paginaPublicas + 1 >= totalPaginasPublicas}>Siguiente</button>
            </div>
          )}
        </section>}

        {/* FILTROS */}
        <section className="dashboard-filters">

          <div className="dashboard-list-view-toggle">
            <button type="button" className={mostrarFinalizadas ? 'dashboard-secondary-button' : 'dashboard-primary-button'}
              onClick={() => { setMostrarFinalizadas(false); setSelectedEstado(''); }}>
              Solicitudes activas ({totalSolicitudes - finalizadas})
            </button>
            <button type="button" className={mostrarFinalizadas ? 'dashboard-primary-button' : 'dashboard-secondary-button'}
              onClick={() => { setMostrarFinalizadas(true); setSelectedEstado(''); }}>
              Ver finalizadas ({finalizadas})
            </button>
          </div>

          <div className="filter-grid row g-3 align-items-end">

            <div className="col-12 filter-field">
              <label htmlFor="buscar" className="form-label">
                Buscar solicitud
              </label>

              <input
                id="buscar"
                type="text"
                className="form-control"
                placeholder="Buscar por candidato, código o cargo..."
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
              />
            </div>

            <div className="col-12 filter-field">
              <label htmlFor="familia" className="form-label">
                Familia de cargo
              </label>

              <select
                id="familia"
                className="form-select"
                value={selectedFamilia}
                onChange={(e) => setSelectedFamilia(e.target.value)}
              >
                <option value="">Todas las familias</option>

                {familias.map((familia) => (
                  <option key={familia} value={familia}>
                    {familia}
                  </option>
                ))}
              </select>
            </div>

            <div className="col-12 filter-field">
              <label htmlFor="estado" className="form-label">
                Estado de solicitud
              </label>

              <select
                id="estado"
                className="form-select"
                value={selectedEstado}
                onChange={(e) => setSelectedEstado(e.target.value)}
              >
                <option value="">Todos los estados</option>
                {!mostrarFinalizadas && <><option value="Pendiente">Pendiente</option><option value="En proceso">En proceso</option></>}
                {mostrarFinalizadas && <option value="Finalizada">Finalizada</option>}
              </select>
            </div>

            <div className="col-12 filter-actions">
              <button
                type="button"
                className="dashboard-secondary-button"
                onClick={limpiarFiltros}
              >
                Limpiar filtros
              </button>
            </div>

          </div>
        </section>

        {/* TABLERO DE JEFATURA / TABLA OPERATIVA */}
        <section className="dashboard-list">

          <div className="table-heading">
            <h2>{esAdmin && vistaSolicitudes === 'kanban' ? 'TABLERO KANBAN DE SOLICITUDES' : mostrarFinalizadas ? 'SOLICITUDES FINALIZADAS' : 'SOLICITUDES ACTIVAS'}</h2>

            <span>
              {loading
                ? 'Cargando registros...'
                : `Mostrando ${esAdmin && vistaSolicitudes === 'kanban' ? solicitudesKanban.length : solicitudesFiltradas.length} registros`}
            </span>
          </div>

          {esAdmin && <div className="kanban-view-toggle" role="group" aria-label="Vista de solicitudes">
            <button type="button" className={vistaSolicitudes === 'kanban' ? 'dashboard-primary-button' : 'dashboard-secondary-button'}
              aria-pressed={vistaSolicitudes === 'kanban'} onClick={() => setVistaSolicitudes('kanban')}>Tablero Kanban</button>
            <button type="button" className={vistaSolicitudes === 'tabla' ? 'dashboard-primary-button' : 'dashboard-secondary-button'}
              aria-pressed={vistaSolicitudes === 'tabla'} onClick={() => setVistaSolicitudes('tabla')}>Vista de tabla</button>
            <span className="kanban-readonly-note">Vista de jefatura · solo lectura</span>
          </div>}

          {esAdmin && vistaSolicitudes === 'kanban' && <div className="kanban-board" aria-label="Solicitudes por estado">
            {[
              { estado: 'Pendiente', clase: 'pending' },
              { estado: 'En proceso', clase: 'progress' },
              { estado: 'Finalizada', clase: 'finished' },
            ].map(({ estado, clase }) => {
              const tarjetas = solicitudesKanban.filter((item) => (item.estado || 'Pendiente') === estado);
              const expandida = Boolean(columnasKanbanExpandidas[estado]);
              const tarjetasVisibles = expandida ? tarjetas : tarjetas.slice(0, 3);
              return <section className={`kanban-column kanban-column-${clase}`} key={estado} aria-labelledby={`kanban-${clase}`}>
                <header className="kanban-column-heading">
                  <h3 id={`kanban-${clase}`}>{estado}</h3>
                  <span>{tarjetas.length}</span>
                </header>
                <div className="kanban-cards">
                  {loading ? <p className="kanban-empty">Cargando solicitudes…</p> : tarjetas.length === 0
                    ? <p className="kanban-empty">No hay solicitudes en esta etapa.</p>
                    : tarjetasVisibles.map((item) => <article className="kanban-card" key={item.idSolicitud}>
                      <div className="kanban-card-topline">
                        <strong>SOL-{item.idSolicitud}</strong>
                        <span className={`status-badge ${getBadgeStyle(estado)}`}>{estado}</span>
                      </div>
                      <h4>{item.nombreCandidato || 'Sin candidato'}</h4>
                      <p className="kanban-card-role">{item.cargo || 'Cargo sin especificar'}</p>
                      <dl>
                        <div><dt>Familia</dt><dd>{item.familiaCargo || '—'}</dd></div>
                        <div><dt>Fecha</dt><dd>{formatearFecha(item.fechaSolicitud)}</dd></div>
                        {estado === 'Finalizada' && <div><dt>Resultado</dt><dd>{item.resultadoSeleccion === 'SELECCIONADO' ? 'Seleccionado' : item.resultadoSeleccion === 'NO_SELECCIONADO' ? 'No seleccionado' : 'Sin registrar'}</dd></div>}
                      </dl>
                    </article>)}
                  {!loading && tarjetas.length > 3 && <button type="button" className="kanban-collapse-button"
                    aria-expanded={expandida}
                    onClick={() => setColumnasKanbanExpandidas((actuales) => ({ ...actuales, [estado]: !actuales[estado] }))}>
                    {expandida ? 'Ver menos' : `Ver más (${tarjetas.length - 3})`}
                  </button>}
                </div>
              </section>;
            })}
          </div>}

          {(!esAdmin || vistaSolicitudes === 'tabla') && <div className="table-responsive">
            <table className="table dashboard-table mb-0">

              <thead>
                <tr>
                  <th>CÓDIGO</th>
                  <th>CANDIDATO</th>
                  <th>FAMILIA DE CARGO</th>
                  <th>CARGO</th>
                  <th>FECHA</th>
                  <th>ESTADO</th>
                </tr>
              </thead>

              <tbody>

                {loading && (
                  <tr>
                    <td colSpan="6" className="table-message">
                      Cargando solicitudes...
                    </td>
                  </tr>
                )}

                {!loading && solicitudesFiltradas.length === 0 && (
                  <tr>
                    <td colSpan="6" className="table-message">
                      No se encontraron solicitudes.
                    </td>
                  </tr>
                )}

                {!loading && solicitudesFiltradas.map((item) => (
                  <React.Fragment key={item.idSolicitud}>

                    {/* FILA DE LA SOLICITUD */}
                    <tr>
                      <td className="table-code">
                        SOL-{item.idSolicitud}
                      </td>

                      <td className="table-candidate">
                        {item.nombreCandidato ? (
                          <button
                            type="button"
                            className="candidate-link"
                            onClick={() =>
                              desplegarCandidato(
                                item.idCandidato,
                                item.idSolicitud
                              )
                            }
                            disabled={!item.idCandidato}
                          >
                            {item.nombreCandidato}
                            {solicitudExpandida === item.idSolicitud ? ' ▲' : ' ▼'}
                          </button>
                        ) : (
                          'Sin candidato'
                        )}
                      </td>

                      <td>{item.familiaCargo || '—'}</td>
                      <td>{item.cargo || '—'}</td>
                      <td>{formatearFecha(item.fechaSolicitud)}</td>

                      <td>
                        {mostrarFinalizadas ? (
                          <div className="finished-status-cell">
                            <span className={`status-badge ${getBadgeStyle(item.estado)}`}>Finalizada</span>
                            <span className={`selection-result ${item.resultadoSeleccion === 'SELECCIONADO' ? 'is-selected' : 'is-not-selected'}`}>
                              {item.resultadoSeleccion === 'SELECCIONADO' ? 'Seleccionado' : item.resultadoSeleccion === 'NO_SELECCIONADO' ? 'No seleccionado' : 'Decisión no registrada'}
                            </span>
                          </div>
                        ) : usuario?.rol === 'EVALUADOR' ? (
                          <select
                            className="form-select form-select-sm"
                            value={item.estado || 'Pendiente'}
                            disabled={actualizandoEstado === item.idSolicitud}
                            onChange={(e) =>
                              solicitarCambioEstado(item.idSolicitud, e.target.value, item.estado || 'Pendiente')
                            }
                          >
                            <option value="Pendiente">Pendiente</option>
                            <option value="En proceso">En proceso</option>
                            <option value="Finalizada">Finalizada</option>
                          </select>
                        ) : (
                          <span className={`status-badge ${getBadgeStyle(item.estado)}`}>
                            {item.estado || 'Sin estado'}
                          </span>
                        )}
                      </td>
                    </tr>

                    {/* INFORMACIÓN DESPLEGABLE DEL CANDIDATO */}
                    {solicitudExpandida === item.idSolicitud && (
                      <tr>
                        <td colSpan="6">
                          <div className="p-3 bg-light rounded">

                            <h6 className="mb-3">
                              Información del candidato
                            </h6>

                            {cargandoDetalle ? (
                              <p className="mb-0">
                                Cargando información...
                              </p>
                            ) : errorDetalle ? (
                              <p className="text-danger mb-0" role="alert">
                                {errorDetalle}
                              </p>
                            ) : detalleCandidato ? (
                              <>
                                <p>
                                  <strong>Nombre:</strong>{' '}
                                  {detalleCandidato.nombre || '—'}
                                </p>

                                <p>
                                  <strong>Correo:</strong>{' '}
                                  {detalleCandidato.correo || '—'}
                                </p>

                                <p>
                                  <strong>Teléfono:</strong>{' '}
                                  {detalleCandidato.telefono || '—'}
                                </p>

                                <div className="candidate-actions">
                                  {usuario?.rol === 'EVALUADOR' && (
                                    <button type="button" className="btn btn-outline-primary"
                                      onClick={() => abrirAgendaEntrevista(item)}>
                                      Agendar entrevista
                                    </button>
                                  )}

                                  {detalleCandidato.cvPath ? (
                                    <button
                                      type="button"
                                      className="btn btn-primary"
                                      onClick={() =>
                                        window.open(
                                          candidatoService.urlCv(item.idCandidato),
                                          '_blank'
                                        )
                                      }
                                    >
                                      Ver CV
                                    </button>
                                  ) : (
                                    <span className="text-muted">
                                      No hay un CV registrado.
                                    </span>
                                  )}
                                </div>

                                <section className="evaluation-history" aria-labelledby={`evaluation-history-${item.idSolicitud}`}>
                                  <h6 id={`evaluation-history-${item.idSolicitud}`}>Entrevistas y feedback</h6>
                                  {cargandoHistorial ? <p>Cargando historial...</p> : null}
                                  {errorHistorial && <p className="text-danger" role="alert">{errorHistorial}</p>}
                                  {!cargandoHistorial && !errorHistorial && historialEvaluaciones.length === 0 && (
                                    <p className="text-muted">Aún no hay comentarios de entrevista.</p>
                                  )}
                                  {historialEvaluaciones.map((entry) => (
                                    <article className="evaluation-history-entry" key={entry.id}>
                                      <div className="evaluation-history-meta">
                                        <strong>{entry.estadoAnterior} → {entry.estadoNuevo}</strong>
                                        <span>{entry.fechaCambio ? new Date(entry.fechaCambio).toLocaleString('es-CL') : ''}</span>
                                      </div>
                                      <p><strong>Evaluador:</strong> {entry.nombreEvaluador || '—'}</p>
                                      <p><strong>Comentario de entrevista:</strong> {entry.comentarioEvaluador}</p>
                                      {entry.estadoAnalisisIa === 'COMPLETADA' ? renderResultadoIa(entry.resultadoIa, entry.puntuacionIa) : (
                                        <div className="ai-feedback-unavailable">
                                          <p>{entry.estadoAnalisisIa === 'HISTORICO'
                                            ? 'Registro histórico previo a la evaluación asistida por IA.'
                                            : entry.estadoAnalisisIa === 'SIN_EVIDENCIA'
                                              ? (entry.resultadoIa?.mensaje || 'No hay texto suficiente para generar una nota.')
                                              : entry.resultadoIa?.mensaje || 'El análisis de IA está pendiente o no pudo completarse.'}</p>
                                          {usuario?.rol === 'EVALUADOR' && ['ERROR', 'PENDIENTE', 'ANALIZANDO'].includes(entry.estadoAnalisisIa) && (
                                            <button type="button" className="btn btn-outline-primary btn-sm"
                                              disabled={generandoFeedbackId === entry.id}
                                              onClick={() => generarFeedbackNuevamente(item.idSolicitud, entry.id)}>
                                              {generandoFeedbackId === entry.id ? 'Generando...' : 'Reintentar análisis'}
                                            </button>
                                          )}
                                        </div>
                                      )}
                                    </article>
                                  ))}
                                </section>
                              </>
                            ) : null}

                          </div>
                        </td>
                      </tr>
                    )}

                  </React.Fragment>
                ))}

              </tbody>
            </table>
          </div>}
        </section>

        {/* DISTRIBUCIÓN */}
        <section className="dashboard-distribution">

          <h2>SOLICITUDES POR FAMILIA DE CARGO</h2>

          {loading ? (
            <p>Calculando distribución...</p>
          ) : distribucionFamilias.length === 0 ? (
            <p>No hay solicitudes para mostrar.</p>
          ) : (
            <div className="distribution-list">

              {distribucionFamilias.map(([familia, cantidad]) => {
                const porcentaje = totalSolicitudes
                  ? Math.round((cantidad / totalSolicitudes) * 100)
                  : 0;

                return (
                  <div className="distribution-item" key={familia}>

                    <div className="distribution-labels">
                      <span>{familia}</span>
                      <strong>{porcentaje}% ({cantidad})</strong>
                    </div>

                    <div className="progress distribution-track">
                      <div
                        className="progress-bar distribution-bar"
                        role="progressbar"
                        style={{ width: `${porcentaje}%` }}
                        aria-valuenow={porcentaje}
                        aria-valuemin="0"
                        aria-valuemax="100"
                      />
                    </div>

                  </div>
                );
              })}

            </div>
          )}

        </section>

        <footer className="dashboard-footer">
          AQUACHILE · SISTEMA DE GESTIÓN DE EVALUACIONES PSICOLABORALES
        </footer>

      </main>

      {revisionPendiente && (
        <div className="evaluation-modal-backdrop" role="presentation">
          <section className="evaluation-modal public-review-modal" role="dialog" aria-modal="true" aria-labelledby="public-review-title">
            <div className="evaluation-modal-heading">
              <div>
                <p className="evaluation-modal-eyebrow">POSTULACIÓN · {revisionPendiente.postulacion.nombre}</p>
                <h2 id="public-review-title">{revisionPendiente.decision === 'ACEPTADA' ? 'Aceptar postulación' : 'Rechazar postulación'}</h2>
                <p>{revisionPendiente.decision === 'ACEPTADA'
                  ? 'Se creará la ficha del candidato y una solicitud activa para el cargo.'
                  : 'La postulación se retirará de pendientes y quedará guardada como rechazada.'}</p>
              </div>
              <button type="button" className="evaluation-modal-close" aria-label="Cerrar"
                disabled={procesandoRevision} onClick={() => setRevisionPendiente(null)}>×</button>
            </div>
            <form onSubmit={(event) => { event.preventDefault(); guardarRevisionPostulacion(); }}>
              <label className="form-label" htmlFor="comentarioRevision">Comentario de revisión <span>(opcional)</span></label>
              <textarea id="comentarioRevision" className="form-control evaluation-comment-input"
                value={comentarioRevision} maxLength={5000}
                placeholder="Agrega una observación si es necesario..."
                onChange={(event) => setComentarioRevision(event.target.value)} />
              <div className="evaluation-modal-hint">{comentarioRevision.length}/5000 caracteres</div>
              {errorRevision && <p className="text-danger" role="alert">{errorRevision}</p>}
              <div className="evaluation-modal-actions">
                <button type="button" className="btn btn-outline-secondary" disabled={procesandoRevision}
                  onClick={() => setRevisionPendiente(null)}>Cancelar</button>
                <button type="submit" className={`btn ${revisionPendiente.decision === 'ACEPTADA' ? 'btn-primary' : 'btn-danger'}`}
                  disabled={procesandoRevision}>
                  {procesandoRevision ? 'Guardando revisión…' : revisionPendiente.decision === 'ACEPTADA' ? 'Aceptar y crear solicitud' : 'Confirmar rechazo'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {cambioPendiente && (
        <div className="evaluation-modal-backdrop" role="presentation">
          <section className="evaluation-modal" role="dialog" aria-modal="true" aria-labelledby="evaluation-modal-title">
            <div className="evaluation-modal-heading">
              <div>
                <p className="evaluation-modal-eyebrow">SOL-{cambioPendiente.idSolicitud}</p>
                <h2 id="evaluation-modal-title">Registrar resultado de entrevista</h2>
                <p>El cambio a «{cambioPendiente.nuevoEstado}» requiere un comentario del evaluador.</p>
              </div>
              <button type="button" className="evaluation-modal-close" aria-label="Cerrar"
                disabled={procesandoCambio} onClick={() => setCambioPendiente(null)}>×</button>
            </div>

            {!resultadoCambio && (
              <form onSubmit={(event) => { event.preventDefault(); guardarCambioEstado(); }}>
                <label className="form-label" htmlFor="comentarioEvaluador">Comentario o resumen de la entrevista <span aria-hidden="true">*</span></label>
                <textarea id="comentarioEvaluador" className="form-control evaluation-comment-input"
                  value={comentarioEvaluador} maxLength={5000} required
                  placeholder="Describe respuestas, experiencia y evidencias observadas durante la entrevista..."
                  onChange={(event) => setComentarioEvaluador(event.target.value)} />
                <div className="evaluation-modal-hint">{comentarioEvaluador.length}/5000 caracteres</div>
                {cambioPendiente.nuevoEstado === 'Finalizada' && (
                  <fieldset className="selection-outcome-fieldset">
                    <legend>Resultado de la postulación <span aria-hidden="true">*</span></legend>
                    <label><input type="radio" name="resultadoSeleccion" value="SELECCIONADO"
                      checked={resultadoSeleccion === 'SELECCIONADO'} onChange={(event) => setResultadoSeleccion(event.target.value)} required /> Seleccionado</label>
                    <label><input type="radio" name="resultadoSeleccion" value="NO_SELECCIONADO"
                      checked={resultadoSeleccion === 'NO_SELECCIONADO'} onChange={(event) => setResultadoSeleccion(event.target.value)} required /> No seleccionado</label>
                  </fieldset>
                )}
                {errorEstado && <p className="text-danger" role="alert">{errorEstado}</p>}
                <div className="evaluation-modal-actions">
                  <button type="button" className="btn btn-outline-secondary" disabled={procesandoCambio}
                    onClick={() => setCambioPendiente(null)}>Cancelar</button>
                  <button type="submit" className="btn btn-primary"
                    disabled={procesandoCambio || !comentarioEvaluador.trim() || (cambioPendiente.nuevoEstado === 'Finalizada' && !resultadoSeleccion)}>
                    {procesandoCambio ? 'Guardando y analizando...' : 'Guardar y generar feedback'}
                  </button>
                </div>
              </form>
            )}

            {procesandoCambio && resultadoCambio?.estadoAnalisisIa === 'ANALIZANDO' && (
              <div className="ai-feedback-pending" role="status">Comentario guardado. Gemini está revisando el CV y la entrevista...</div>
            )}
            {resultadoCambio && resultadoCambio.estadoAnalisisIa === 'COMPLETADA' && (
              <>
                <div className="evaluation-modal-success">Cambio de estado y comentario guardados.</div>
                {renderResultadoIa(resultadoCambio.resultadoIa, resultadoCambio.puntuacionIa)}
                <p className="evaluation-ai-disclaimer">Sugerencia basada en evidencia disponible; la decisión final corresponde al evaluador.</p>
                <div className="evaluation-modal-actions">
                  <button type="button" className="btn btn-primary" onClick={() => setCambioPendiente(null)}>Cerrar</button>
                </div>
              </>
            )}
            {resultadoCambio && ['ERROR', 'SIN_EVIDENCIA'].includes(resultadoCambio.estadoAnalisisIa) && (
              <>
                <div className="evaluation-modal-success">El cambio de estado y el comentario sí quedaron guardados.</div>
                <div className="ai-feedback-unavailable" role="status">
                  <strong>{resultadoCambio.estadoAnalisisIa === 'ERROR' ? 'No se pudo generar el análisis.' : 'No hay evidencia suficiente para asignar una nota.'}</strong>
                  {renderResultadoIa(resultadoCambio.resultadoIa, resultadoCambio.puntuacionIa)}
                  {resultadoCambio.estadoAnalisisIa === 'ERROR' && (
                    <button type="button" className="btn btn-outline-primary btn-sm" disabled={procesandoCambio}
                      onClick={reintentarFeedbackModal}>
                      Reintentar análisis
                    </button>
                  )}
                </div>
                <div className="evaluation-modal-actions">
                  <button type="button" className="btn btn-primary" onClick={() => setCambioPendiente(null)}>Cerrar</button>
                </div>
              </>
            )}
          </section>
        </div>
      )}

      {entrevistaPendiente && (
        <div className="evaluation-modal-backdrop" role="presentation">
          <section className="evaluation-modal calendar-modal" role="dialog" aria-modal="true" aria-labelledby="calendar-modal-title">
            <div className="evaluation-modal-heading">
              <div>
                <p className="evaluation-modal-eyebrow">SOL-{entrevistaPendiente.solicitud.idSolicitud}</p>
                <h2 id="calendar-modal-title">Agendar entrevista</h2>
                <p>El evento se abrirá en Google Calendar para que puedas revisarlo y guardarlo.</p>
              </div>
              <button type="button" className="evaluation-modal-close" aria-label="Cerrar ventana de agenda"
                onClick={() => setEntrevistaPendiente(null)}>×</button>
            </div>
            <form onSubmit={guardarEntrevistaEnCalendar}>
              <p className="calendar-interview-summary">
                <strong>{entrevistaPendiente.candidato.nombre}</strong> · {entrevistaPendiente.solicitud.cargo}
              </p>
              <div className="calendar-interview-fields">
                <div>
                  <label className="form-label" htmlFor="fechaEntrevista">Fecha</label>
                  <input id="fechaEntrevista" type="date" className="form-control"
                    value={fechaEntrevista}
                    min={new Date(Date.now() - new Date().getTimezoneOffset() * 60_000).toISOString().slice(0, 10)}
                    onChange={(event) => setFechaEntrevista(event.target.value)} required />
                </div>
                <div>
                  <label className="form-label" htmlFor="horaEntrevista">Hora</label>
                  <input id="horaEntrevista" type="time" className="form-control"
                    value={horaEntrevista} onChange={(event) => setHoraEntrevista(event.target.value)} required />
                </div>
                <div>
                  <label className="form-label" htmlFor="duracionEntrevista">Duración</label>
                  <select id="duracionEntrevista" className="form-select" value={duracionEntrevista}
                    onChange={(event) => setDuracionEntrevista(event.target.value)}>
                    <option value="30">30 minutos</option>
                    <option value="45">45 minutos</option>
                    <option value="60">1 hora</option>
                  </select>
                </div>
              </div>
              <p className="calendar-interview-note">Se incluirán al candidato y a ti como invitados, si sus correos están disponibles.</p>
              <div className="evaluation-modal-actions">
                <button type="button" className="btn btn-outline-secondary"
                  onClick={() => setEntrevistaPendiente(null)}>Cancelar</button>
                <button type="submit" className="btn btn-primary">Continuar a Google Calendar</button>
              </div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}
