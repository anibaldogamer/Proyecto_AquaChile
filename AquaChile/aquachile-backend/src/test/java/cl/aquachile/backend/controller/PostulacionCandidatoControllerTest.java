package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.Candidato;
import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.entity.PostulacionPublica;
import cl.aquachile.backend.repository.CandidatoRepository;
import cl.aquachile.backend.service.CandidatoService;
import cl.aquachile.backend.service.CvStorageService;
import cl.aquachile.backend.service.PostulacionPublicaService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PostulacionCandidatoControllerTest {

    @Test
    void validaPaginacionYMapeaPostulaciones() {
        PostulacionPublicaService service = mock(PostulacionPublicaService.class);
        PostulacionPublicaController controller = new PostulacionPublicaController(service);
        assertThrows(ResponseStatusException.class, () -> controller.listarPostulaciones(-1, 10, auth()));
        PostulacionPublica post = new PostulacionPublica();
        post.setIdPostulacion(1L);
        post.setNombre("Eva");
        post.setCorreo("eva@test.cl");
        post.setCvPath("drive:cv");
        post.setFechaPostulacion(OffsetDateTime.now());
        when(service.listar(any(), any())).thenReturn(new PageImpl<>(List.of(post)));

        var page = controller.listarPostulaciones(0, 10, auth());

        assertEquals(1, page.totalElementos());
        assertTrue(page.elementos().getFirst().tieneCv());
    }

    @Test
    void controlaCvDeCandidatoYValidaRegistroInterno() {
        CandidatoRepository repository = mock(CandidatoRepository.class);
        CandidatoService service = mock(CandidatoService.class);
        CvStorageService storage = mock(CvStorageService.class);
        CandidatoController controller = new CandidatoController(repository, service, storage);
        Candidato c = new Candidato();
        c.setIdCandidato(7L);
        c.setNombre("Eva");
        c.setCvPath("historial/eva.pdf");
        when(repository.findAll()).thenReturn(List.of(c));
        when(repository.findById(7L)).thenReturn(Optional.of(c));
        when(storage.obtenerCv("historial/eva.pdf")).thenReturn(new byte[]{1, 2});
        Authentication authentication = auth();
        MockMultipartFile file = new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1});

        assertEquals(1, controller.listarCandidatos().size());
        assertEquals("Eva", controller.obtenerCandidato(7L).getNombre());
        assertEquals("application/pdf", controller.obtenerCv(7L, authentication).getHeaders()
                .getContentType().toString());
        assertThrows(ResponseStatusException.class, () -> controller.obtenerCv(7L, null));
        assertThrows(ResponseStatusException.class, () -> controller.crearCandidato(" ", "a@b.cl", "1",
                "Cargo", "Familia", null, file, authentication));

        when(service.registrarCandidato(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(c);
        assertSame(c, controller.crearCandidato("Eva", "eva@test.cl", "1", "Cargo", "Familia",
                null, file, authentication));
        verify(service).registrarCandidato("Eva", "eva@test.cl", "1", "Cargo", "Familia",
                null, authentication.getName(), file);
    }

    private Authentication auth() {
        return new UsernamePasswordAuthenticationToken("analista@test.cl", "", List.of());
    }
}
