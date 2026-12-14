package cl.aquachile.backend.services;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class SupabaseStorageServiceCoverageTest {
    private static final String BASE = "https://storage.example";
    private static final String KEY = "service-demo";

    @Test
    void subePdfDeCandidatoYDePostulacionAUnaRutaUnica() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new SupabaseStorageService(BASE + "/", KEY, builder.build());
        var cv = new MockMultipartFile("cv", "ana.pdf", "application/pdf", new byte[]{1, 2, 3});

        server.expect(requestTo(BASE + "/storage/v1/object/curriculums/candidatos/4_ana_rojas/CV_ana_rojas.pdf"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", KEY))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + KEY))
                .andExpect(header("x-upsert", "false"))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andRespond(withSuccess());
        server.expect(requestTo(BASE + "/storage/v1/object/curriculums/postulaciones/9_ana_rojas/CV_ana_rojas.pdf"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        assertEquals("candidatos/4_ana_rojas/CV_ana_rojas.pdf", service.subirCv(4L, "Ana Rojas", cv));
        assertEquals("postulaciones/9_ana_rojas/CV_ana_rojas.pdf", service.subirCvPostulacion(9L, "Ana Rojas", cv));
        server.verify();
    }

    @Test
    void descargaCvYEntregaErrorClaroCuandoElAlmacenamientoFalla() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new SupabaseStorageService(BASE, KEY, builder.build());
        byte[] bytes = new byte[]{5, 6, 7};
        server.expect(requestTo(BASE + "/storage/v1/object/curriculums/postulaciones/9_ana/CV_ana.pdf"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("apikey", KEY))
                .andRespond(withSuccess(bytes, MediaType.APPLICATION_PDF));
        server.expect(requestTo(BASE + "/storage/v1/object/curriculums/postulaciones/10_ana/CV_ana.pdf"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.NOT_FOUND));

        assertArrayEquals(bytes, service.obtenerCvPostulacion("postulaciones/9_ana/CV_ana.pdf"));
        RuntimeException error = assertThrows(RuntimeException.class,
                () -> service.obtenerCv("postulaciones/10_ana/CV_ana.pdf"));
        assertTrue(error.getMessage().contains("404"));
        server.verify();
    }

    @Test
    void rechazaArchivosSinExtensionesPermitidas() {
        var service = new SupabaseStorageService(BASE, KEY);
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.subirCv(1L, "Eva",
                new MockMultipartFile("cv", "sin-extension", "application/pdf", new byte[]{1})))
                .getMessage().contains("extensión válida"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.subirCv(1L, "Eva",
                new MockMultipartFile("cv", "cv.exe", "application/pdf", new byte[]{1})))
                .getMessage().contains("Extensión de archivo no permitida"));
    }
}
