package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.Candidato;
import cl.aquachile.backend.entity.LogEstadoSolicitud;
import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.LogEstadoSolicitudRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;
import cl.aquachile.backend.service.SolicitudEvaluacionService;
import cl.aquachile.backend.services.FeedbackIaService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SolicitudEvaluacionControllerTest {

    private SolicitudEvaluacionRepository solicitudes;
    private SolicitudEvaluacionService service;
    private LogEstadoSolicitudRepository logs;
    private FeedbackIaService ai;
    private SolicitudEvaluacionController controller;

    @BeforeEach
    void preparar() {
        solicitudes = mock(SolicitudEvaluacionRepository.class);
        service = mock(SolicitudEvaluacionService.class);
        logs = mock(LogEstadoSolicitudRepository.class);
        ai = mock(FeedbackIaService.class);
        controller = new SolicitudEvaluacionController(solicitudes, service, logs, ai);
    }

    @Test
    void listaSolicitudesConInformacionRelacionada() {
        SolicitudEvaluacion s = solicitud();
        when(solicitudes.findAll()).thenReturn(List.of(s));

        var result = controller.listarSolicitudes();

        assertEquals("Candidato Prueba", result.getFirst().nombreCandidato());
        assertEquals("Analista Prueba", result.getFirst().nombreResponsable());
    }

    @Test
    void actualizaEstadoConElServicioYDevuelveIdDeAuditoria() {
        SolicitudEvaluacion s = solicitud();
        LogEstadoSolicitud log = log(s);
        log.setIdLog(44L);
        log.setEstadoAnalisisIa("PENDIENTE");
        when(service.actualizarEstado(eq(3L), eq("En proceso"), eq("Entrevista realizada"),
                isNull(), any())).thenReturn(log);

        var result = controller.actualizarEstado(3L,
                new SolicitudEvaluacionController.ActualizarEstadoRequest("En proceso", "Entrevista realizada", null),
                mock(Authentication.class));

        assertEquals(44L, result.get("idLog"));
        assertEquals("En proceso", result.get("estado"));
    }

    @Test
    void devuelveHistorialYResultadoDeFeedback() {
        LogEstadoSolicitud log = log(solicitud());
        log.setIdLog(44L);
        log.setFechaCambio(OffsetDateTime.now());
        log.setEstadoAnalisisIa("COMPLETADA");
        log.setPuntuacionIa(new BigDecimal("5.5"));
        log.setResultadoIa(Map.of("resumen", "Buen ajuste"));
        when(solicitudes.existsById(3L)).thenReturn(true);
        when(logs.findBySolicitudIdSolicitudOrderByFechaCambioDesc(3L)).thenReturn(List.of(log));
        when(service.prepararAnalisis(eq(3L), eq(44L), any())).thenReturn(
                new SolicitudEvaluacionService.ContextoAnalisis(3L, 44L, "comentario", "cargo",
                        "familia", "candidato", "cv.pdf"));
        when(ai.analizar(any())).thenReturn(new FeedbackIaService.ResultadoAnalisis(
                "COMPLETADA", new BigDecimal("5.5"), Map.of("resumen", "Buen ajuste")));
        when(service.guardarResultadoAnalisis(eq(44L), eq("COMPLETADA"), any(), any())).thenReturn(log);

        assertEquals("Candidato Prueba", controller.listarEvaluaciones(3L).getFirst().nombreEvaluador());
        assertEquals("COMPLETADA", controller.generarFeedbackIa(3L, 44L, mock(Authentication.class))
                .get("estadoAnalisisIa"));
    }

    @Test
    void historialInexistenteDevuelve404() {
        when(solicitudes.existsById(3L)).thenReturn(false);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.listarEvaluaciones(3L));
        assertEquals(404, error.getStatusCode().value());
    }

    private SolicitudEvaluacion solicitud() {
        Candidato candidato = new Candidato();
        candidato.setIdCandidato(5L);
        candidato.setNombre("Candidato Prueba");
        Responsable responsable = new Responsable();
        responsable.setNombre("Analista Prueba");
        SolicitudEvaluacion s = new SolicitudEvaluacion();
        s.setIdSolicitud(3L);
        s.setCandidato(candidato);
        s.setResponsable(responsable);
        s.setCargo("Técnico");
        s.setFamiliaCargo("Operaciones");
        s.setFechaSolicitud(LocalDate.now());
        s.setEstado("En proceso");
        return s;
    }

    private LogEstadoSolicitud log(SolicitudEvaluacion solicitud) {
        Responsable evaluador = new Responsable();
        evaluador.setNombre("Candidato Prueba");
        LogEstadoSolicitud log = new LogEstadoSolicitud();
        log.setSolicitud(solicitud);
        log.setResponsable(evaluador);
        log.setEstadoAnterior("Pendiente");
        log.setEstadoNuevo("En proceso");
        log.setComentarioEvaluador("Entrevista realizada");
        return log;
    }
}
