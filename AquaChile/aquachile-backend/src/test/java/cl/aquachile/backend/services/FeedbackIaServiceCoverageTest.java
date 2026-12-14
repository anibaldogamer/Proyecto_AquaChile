package cl.aquachile.backend.services;

import cl.aquachile.backend.service.CvStorageService;
import cl.aquachile.backend.service.SolicitudEvaluacionService.ContextoAnalisis;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class FeedbackIaServiceCoverageTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void analizaDocxConEvidenciaMinimizaDatosYCalculaNotaPonderada() throws Exception {
        CvStorageService storage = mock(CvStorageService.class);
        when(storage.obtenerCv("postulaciones/9/cv.docx")).thenReturn(docx(
                "Ana Prueba ana.prueba@example.com RUT 12.345.678-9 teléfono +56 9 1234 5678. "
                        + "Experiencia de dos años en control de calidad y seguridad alimentaria."));
        var setup = service(storage, "clave-demo");
        setup.server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "clave-demo"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("[correo omitido]")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("[identificador omitido]")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("[teléfono omitido]")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ana.prueba@example.com"))))
                .andRespond(withSuccess(geminiResponse(Map.of(
                        "evidenciaSuficiente", true,
                        "notaExperiencia", 6.2,
                        "notaCompetencias", 5.8,
                        "notaEntrevista", 6.5,
                        "fortalezas", List.of("Control de calidad"),
                        "brechas", List.of(),
                        "feedback", "Experiencia pertinente")), MediaType.APPLICATION_JSON));

        var result = setup.service.analizar(contexto("postulaciones/9/cv.docx"));

        assertEquals("COMPLETADA", result.estado());
        assertEquals("6.2", result.puntuacion().toPlainString());
        assertEquals(Map.of("experiencia", 40, "competencias", 30, "entrevista", 30), result.resultado().get("ponderacion"));
        setup.server.verify();
    }

    @Test
    void devuelveSinEvidenciaCuandoGeminiIndicaQueLosAntecedentesNoAlcanzan() throws Exception {
        CvStorageService storage = mock(CvStorageService.class);
        when(storage.obtenerCv("cv.docx")).thenReturn(docx("Experiencia laboral."));
        var setup = service(storage, "clave-demo");
        setup.server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withSuccess(geminiResponse(Map.of(
                        "evidenciaSuficiente", false,
                        "motivoInsuficiencia", "El CV no detalla funciones relacionadas.")), MediaType.APPLICATION_JSON));

        var result = setup.service.analizar(contexto("cv.docx"));

        assertEquals("SIN_EVIDENCIA", result.estado());
        assertNull(result.puntuacion());
        assertEquals("El CV no detalla funciones relacionadas.", result.resultado().get("mensaje"));
        setup.server.verify();
    }

    @Test
    void manejaCvVacioTipoNoAdmitidoYErroresDeGemini() throws Exception {
        CvStorageService storage = mock(CvStorageService.class);
        when(storage.obtenerCv("vacío.docx")).thenReturn(docx("   "));
        when(storage.obtenerCv("cv.txt")).thenReturn(new byte[]{1, 2, 3});
        when(storage.obtenerCv("cv-valido.docx")).thenReturn(docx("Antecedentes suficientes para analizar."));
        var setup = service(storage, "clave-demo");

        var empty = setup.service.analizar(contexto("vacío.docx"));
        assertEquals("SIN_EVIDENCIA", empty.estado());
        assertTrue(empty.resultado().get("mensaje").toString().contains("no contiene texto"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> setup.service.analizar(contexto("cv.txt"))).getMessage().contains("no es PDF ni DOCX"));

        setup.server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andRespond(withSuccess(geminiResponse(Map.of(
                        "evidenciaSuficiente", true, "notaExperiencia", 8,
                        "notaCompetencias", 6, "notaEntrevista", 6)), MediaType.APPLICATION_JSON));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> setup.service.analizar(contexto("cv-valido.docx"))).getMessage().contains("fuera del rango"));
        setup.server.verify();
    }

    private Setup service(CvStorageService storage, String apiKey) {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        return new Setup(new FeedbackIaService(storage, mapper, apiKey, "test-model", builder.build()), server);
    }

    private ContextoAnalisis contexto(String path) {
        return new ContextoAnalisis(1L, 9L, "Entrevista técnica", "Analista Demo",
                "Planta de Proceso", "Ana Prueba", path);
    }

    private byte[] docx(String text) throws Exception {
        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            document.createParagraph().createRun().setText(text);
            document.write(bytes);
            return bytes.toByteArray();
        }
    }

    private String geminiResponse(Map<String, Object> analysis) throws Exception {
        String modelJson = mapper.writeValueAsString(analysis);
        return mapper.writeValueAsString(Map.of("candidates", List.of(Map.of("content", Map.of(
                "parts", List.of(Map.of("text", modelJson)))))));
    }

    private record Setup(FeedbackIaService service, MockRestServiceServer server) { }
}
