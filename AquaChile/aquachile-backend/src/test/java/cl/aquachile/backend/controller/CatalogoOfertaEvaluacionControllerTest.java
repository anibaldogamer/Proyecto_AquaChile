package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.Candidato;
import cl.aquachile.backend.entity.Evaluacion;
import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.EvaluacionRepository;
import cl.aquachile.backend.repository.OfertaLaboralRepository;
import cl.aquachile.backend.service.CatalogoCargosService;
import cl.aquachile.backend.service.OfertaLaboralService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CatalogoOfertaEvaluacionControllerTest {

    @Test
    void exponeCatalogoDeCargos() {
        var response = new CatalogoCargosController(new CatalogoCargosService()).listarCargos();
        assertTrue(response.containsKey("Piscicultura y Alevinaje"));
    }

    @Test
    void transformaEvaluacionesConDatosDeSolicitudYCandidato() {
        EvaluacionRepository repository = mock(EvaluacionRepository.class);
        SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
        solicitud.setIdSolicitud(8L);
        solicitud.setCargo("Técnico en Acuicultura");
        Candidato candidato = new Candidato();
        candidato.setNombre("Eva Prueba");
        solicitud.setCandidato(candidato);
        Evaluacion evaluacion = new Evaluacion();
        evaluacion.setIdEvaluacion(5L);
        evaluacion.setSolicitud(solicitud);
        evaluacion.setFechaEvaluacion(LocalDate.now());
        evaluacion.setEstado("Finalizada");
        evaluacion.setResultadoGeneral("Adecuada");
        when(repository.findAll()).thenReturn(List.of(evaluacion));

        var result = new EvaluacionController(repository).listarEvaluaciones();

        assertEquals(1, result.size());
        assertEquals("Eva Prueba", result.getFirst().nombreCandidato());
        assertEquals("Técnico en Acuicultura", result.getFirst().cargo());
    }

    @Test
    void convierteOfertaYPermiteCrearConAutorizacionAdmin() {
        OfertaLaboralRepository repository = mock(OfertaLaboralRepository.class);
        OfertaLaboralService service = mock(OfertaLaboralService.class);
        OfertaLaboral oferta = oferta();
        when(service.listarPublicadas()).thenReturn(List.of(oferta));
        when(service.crear(any(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        OfertaLaboralController controller = new OfertaLaboralController(service);
        var admin = new UsernamePasswordAuthenticationToken("admin@test.cl", "",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertEquals("Técnico de Calidad", controller.listarPublicadas().getFirst().cargo());
        var request = new OfertaLaboralController.OfertaRequest("Técnico de Calidad",
                "Planta de Proceso y Calidad", "Puerto Montt", "PRESENCIAL", LocalDate.now(),
                1, "Descripción", "Funciones", "Requisitos", "Beneficios", null, null, false);
        var result = controller.crear(request, admin);

        assertEquals("Puerto Montt", result.ubicacion());
        verify(service).crear(any(OfertaLaboral.class), same(admin));
        verifyNoInteractions(repository);
    }

    private OfertaLaboral oferta() {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setIdOferta(2L);
        oferta.setCargo("Técnico de Calidad");
        oferta.setFamiliaCargo("Planta de Proceso y Calidad");
        oferta.setUbicacion("Puerto Montt");
        oferta.setModalidad("PRESENCIAL");
        oferta.setFechaPublicacion(LocalDate.now());
        oferta.setCupos(1);
        oferta.setDescripcion("Descripción");
        oferta.setFunciones("Funciones");
        oferta.setRequisitos("Requisitos");
        oferta.setBeneficios("Beneficios");
        return oferta;
    }
}
