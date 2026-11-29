package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.LogEstadoSolicitud;
import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.LogEstadoSolicitudRepository;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SolicitudEvaluacionServiceTest {

    private SolicitudEvaluacionRepository solicitudes;
    private ResponsableRepository responsables;
    private LogEstadoSolicitudRepository logs;
    private SolicitudEvaluacionService service;

    @BeforeEach
    void preparar() {
        solicitudes = mock(SolicitudEvaluacionRepository.class);
        responsables = mock(ResponsableRepository.class);
        logs = mock(LogEstadoSolicitudRepository.class);
        service = new SolicitudEvaluacionService(solicitudes, responsables, logs);
    }

    @Test
    void rechazaCambiosSinComentario() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "En proceso", "  ", null, autenticacion("ROLE_EVALUADOR")));

        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(solicitudes, responsables, logs);
    }

    @Test
    void rechazaEstadoInvalidoYComentarioDemasiadoLargo() {
        var auth = autenticacion("ROLE_EVALUADOR");
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "Rechazada", "comentario", null, auth))
                .getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "En proceso", "x".repeat(5001), null, auth))
                .getStatusCode().value());
        verifyNoInteractions(solicitudes, responsables, logs);
    }

    @Test
    void impideQueElAnalistaCambieElEstado() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "En proceso", "Entrevista realizada", null,
                        autenticacion("ROLE_ANALISTA")));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(solicitudes, responsables, logs);
    }

    @Test
    void exigeResultadoAlFinalizar() {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setEstado("En proceso");
        when(solicitudes.findById(1L)).thenReturn(Optional.of(solicitud));
        when(responsables.findByCorreoIgnoreCase("evaluador@prueba.cl"))
                .thenReturn(Optional.of(new Responsable()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "Finalizada", "Entrevista completada", null,
                        autenticacion("ROLE_EVALUADOR")));

        assertEquals(400, error.getStatusCode().value());
        verify(solicitudes, never()).save(any());
        verify(logs, never()).save(any());
    }

    @Test
    void rechazaSolicitudInexistenteYEstadoSinCambios() {
        var auth = autenticacion("ROLE_EVALUADOR");
        when(solicitudes.findById(1L)).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "En proceso", "Entrevista", null, auth))
                .getStatusCode().value());

        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setEstado("En proceso");
        when(solicitudes.findById(2L)).thenReturn(Optional.of(solicitud));
        when(responsables.findByCorreoIgnoreCase("evaluador@prueba.cl"))
                .thenReturn(Optional.of(new Responsable()));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(2L, "En proceso", "Entrevista", null, auth))
                .getStatusCode().value());
    }

    @Test
    void preparaContextoDeAnalisisYMarcaErrorAlGuardarResultado() {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setCargo("Analista");
        solicitud.setFamiliaCargo("Administración");
        cl.aquachile.backend.entity.Candidato candidato = new cl.aquachile.backend.entity.Candidato();
        candidato.setNombre("Eva");
        candidato.setCvPath("cv.pdf");
        solicitud.setCandidato(candidato);
        LogEstadoSolicitud log = new LogEstadoSolicitud();
        log.setSolicitud(solicitud);
        log.setComentarioEvaluador("Comentario de entrevista");
        when(logs.findWithContextByIdLogAndSolicitudIdSolicitud(4L, 2L)).thenReturn(Optional.of(log));
        when(logs.findById(4L)).thenReturn(Optional.of(log));
        when(logs.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var auth = autenticacion("ROLE_EVALUADOR");

        var contexto = service.prepararAnalisis(2L, 4L, auth);
        assertEquals("ANALIZANDO", log.getEstadoAnalisisIa());
        var guardado = service.guardarResultadoAnalisis(4L, "ERROR", null, java.util.Map.of("error", "prueba"));

        assertEquals("Analista", contexto.cargo());
        assertEquals("Eva", contexto.nombreCandidato());
        assertEquals("ERROR", guardado.getEstadoAnalisisIa());
    }

    @Test
    void guardaComentarioResultadoYRegistroDeAuditoria() {
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setEstado("En proceso");
        Responsable responsable = new Responsable();
        when(solicitudes.findById(1L)).thenReturn(Optional.of(solicitud));
        when(responsables.findByCorreoIgnoreCase("evaluador@prueba.cl"))
                .thenReturn(Optional.of(responsable));
        when(solicitudes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(logs.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        LogEstadoSolicitud log = service.actualizarEstado(1L, "Finalizada", "  Buen ajuste al cargo.  ",
                "SELECCIONADO", autenticacion("ROLE_EVALUADOR"));

        assertEquals("Finalizada", solicitud.getEstado());
        assertEquals("SELECCIONADO", solicitud.getResultadoSeleccion());
        assertEquals("Buen ajuste al cargo.", log.getComentarioEvaluador());
        assertEquals("En proceso", log.getEstadoAnterior());
        assertEquals("Finalizada", log.getEstadoNuevo());
        assertEquals("PENDIENTE", log.getEstadoAnalisisIa());
        assertSame(responsable, log.getResponsable());
        verify(solicitudes).save(solicitud);
        verify(logs).save(log);
    }

    private UsernamePasswordAuthenticationToken autenticacion(String rol) {
        return new UsernamePasswordAuthenticationToken("evaluador@prueba.cl", "",
                List.of(new SimpleGrantedAuthority(rol)));
    }
}
