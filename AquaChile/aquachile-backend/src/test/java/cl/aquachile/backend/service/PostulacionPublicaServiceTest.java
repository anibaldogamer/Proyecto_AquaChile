package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.Candidato;
import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.entity.PostulacionPublica;
import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.CandidatoRepository;
import cl.aquachile.backend.repository.OfertaLaboralRepository;
import cl.aquachile.backend.repository.PostulacionPublicaRepository;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PostulacionPublicaServiceTest {

    private PostulacionPublicaRepository postulaciones;
    private CvStorageService storage;
    private ApplicationEventPublisher events;
    private OfertaLaboralRepository ofertas;
    private CandidatoRepository candidatos;
    private SolicitudEvaluacionRepository solicitudes;
    private ResponsableRepository responsables;
    private PostulacionPublicaService service;

    @BeforeEach
    void preparar() {
        postulaciones = mock(PostulacionPublicaRepository.class);
        storage = mock(CvStorageService.class);
        events = mock(ApplicationEventPublisher.class);
        ofertas = mock(OfertaLaboralRepository.class);
        candidatos = mock(CandidatoRepository.class);
        solicitudes = mock(SolicitudEvaluacionRepository.class);
        responsables = mock(ResponsableRepository.class);
        service = new PostulacionPublicaService(postulaciones, storage, events, ofertas,
                candidatos, solicitudes, responsables);
    }

    @Test
    void publicarPostulacionExigeOfertaActiva() {
        when(ofertas.findById(4L)).thenReturn(Optional.empty());
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarPostulacion("Eva", "eva@prueba.cl", "", 4L,
                        new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1})));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(storage, events);
    }

    @Test
    void registraPostulacionGuardaCvYNotifica() {
        OfertaLaboral oferta = ofertaPublicada();
        when(ofertas.findById(4L)).thenReturn(Optional.of(oferta));
        when(postulaciones.save(any())).thenAnswer(invocation -> {
            PostulacionPublica p = invocation.getArgument(0);
            if (p.getIdPostulacion() == null) p.setIdPostulacion(51L);
            return p;
        });
        when(storage.subirCvPostulacion(eq(51L), eq("Eva Rojas"), any()))
                .thenReturn("drive://postulaciones/51/cv.pdf");

        PostulacionPublica result = service.registrarPostulacion(" Eva Rojas ", " eva@prueba.cl ",
                " 999 ", 4L, new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1}));

        assertEquals("Eva Rojas", result.getNombre());
        assertEquals("eva@prueba.cl", result.getCorreo());
        assertEquals("PENDIENTE", result.getEstado());
        assertEquals("drive://postulaciones/51/cv.pdf", result.getCvPath());
        assertEquals("Técnico en Acuicultura", result.getCargo());
        verify(postulaciones, times(2)).save(result);
        verify(events).publishEvent(any(Object.class));
    }

    @Test
    void analistaPuedeRechazarYGuardarComentario() {
        PostulacionPublica p = postulacionPendiente();
        Responsable responsable = responsable();
        when(postulaciones.findById(51L)).thenReturn(Optional.of(p));
        when(responsables.findByCorreoIgnoreCase("analista@prueba.cl"))
                .thenReturn(Optional.of(responsable));
        when(postulaciones.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.revisar(51L, "RECHAZADA", "  Falta experiencia  ", auth("ROLE_ANALISTA_RECLUTAMIENTO"));

        assertEquals("RECHAZADA", result.estado());
        assertNull(result.idCandidato());
        assertEquals("Falta experiencia", p.getObservacionesRevision());
        assertEquals(20L, p.getIdResponsableRevision());
        verify(candidatos, never()).save(any());
        verify(solicitudes, never()).save(any());
    }

    @Test
    void aceptarCreaCandidatoYSolicitudActiva() {
        PostulacionPublica p = postulacionPendiente();
        Responsable responsable = responsable();
        when(postulaciones.findById(51L)).thenReturn(Optional.of(p));
        when(responsables.findByCorreoIgnoreCase("admin@prueba.cl"))
                .thenReturn(Optional.of(responsable));
        when(candidatos.save(any())).thenAnswer(invocation -> {
            Candidato c = invocation.getArgument(0);
            c.setIdCandidato(71L);
            return c;
        });
        when(solicitudes.save(any())).thenAnswer(invocation -> {
            SolicitudEvaluacion s = invocation.getArgument(0);
            s.setIdSolicitud(81L);
            return s;
        });
        when(postulaciones.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.revisar(51L, "ACEPTADA", null, auth("ROLE_ADMIN"));

        assertEquals("ACEPTADA", result.estado());
        assertEquals(71L, result.idCandidato());
        assertEquals(81L, result.idSolicitud());
        verify(candidatos).save(argThat(c -> "Eva Prueba".equals(c.getNombre())));
        verify(solicitudes).save(argThat(s -> "Pendiente".equals(s.getEstado())
                && "Técnico en Acuicultura".equals(s.getCargo())));
    }

    @Test
    void bloqueaRolesSinPermisoParaListarPostulaciones() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.obtenerEstadisticas(auth("ROLE_EVALUADOR")));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(postulaciones);
    }

    private OfertaLaboral ofertaPublicada() {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setIdOferta(4L);
        oferta.setCargo("Técnico en Acuicultura");
        oferta.setFamiliaCargo("Piscicultura y Alevinaje");
        oferta.setPublicada(true);
        return oferta;
    }

    private PostulacionPublica postulacionPendiente() {
        PostulacionPublica p = new PostulacionPublica();
        p.setIdPostulacion(51L);
        p.setNombre("Eva Prueba");
        p.setCorreo("eva@prueba.cl");
        p.setTelefono("999");
        p.setCargo("Técnico en Acuicultura");
        p.setFamiliaCargo("Piscicultura y Alevinaje");
        p.setCvPath("drive://postulaciones/51/cv.pdf");
        p.setEstado("PENDIENTE");
        return p;
    }

    private Responsable responsable() {
        Responsable r = new Responsable();
        r.setIdResponsable(20L);
        return r;
    }

    private UsernamePasswordAuthenticationToken auth(String role) {
        String email = "ROLE_ADMIN".equals(role) ? "admin@prueba.cl" : "analista@prueba.cl";
        return new UsernamePasswordAuthenticationToken(email, "", List.of(new SimpleGrantedAuthority(role)));
    }
}
