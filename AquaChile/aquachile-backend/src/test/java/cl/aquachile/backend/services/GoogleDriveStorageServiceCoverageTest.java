package cl.aquachile.backend.services;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GoogleDriveStorageServiceCoverageTest {
    private static final String URL = "https://script.google.com/macros/s/demo/exec";
    private static final String SECRET = "s".repeat(64);
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void cargaCvConRutaNormalizadaYDevuelveRutaDelArchivo() throws Exception {
        HttpClient client = mock(HttpClient.class);
        respond(client, response(200, "{\"ok\":true,\"fileId\":\"drive_31-abc\"}"));
        var service = new GoogleDriveStorageService(URL, SECRET, mapper, client);
        var file = new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1, 2, 3});

        String path = service.subirCv("candidatos", 31L, "Ána de Prueba", file);

        assertEquals("drive:drive_31-abc|CV_ana_de_prueba.pdf", path);
        var request = capture(client, 0);
        assertEquals("POST", request.method());
        assertEquals(URI.create(URL), request.uri());
        verify(client).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    void descargaContenidoYSigueRedireccionDeAppsScriptSinReenviarCredenciales() throws Exception {
        HttpClient client = mock(HttpClient.class);
        respond(client,
                response(302, "", Map.of("location", List.of("https://script.googleusercontent.com/download?id=1"))),
                response(200, "{\"ok\":true,\"base64\":\"" + Base64.getEncoder().encodeToString(new byte[]{8, 7, 6}) + "\"}"));
        var service = new GoogleDriveStorageService(URL, SECRET, mapper, client);

        assertArrayEquals(new byte[]{8, 7, 6}, service.obtenerCv("drive:file-1|CV_demo.pdf"));

        var requests = captureAll(client);
        assertEquals(2, requests.size());
        assertEquals("POST", requests.get(0).method());
        assertEquals("GET", requests.get(1).method());
        assertEquals("https://script.googleusercontent.com/download?id=1", requests.get(1).uri().toString());
    }

    @Test
    void rechazaRespuestasHttpYErroresDeclaradosPorElPuente() throws Exception {
        HttpClient httpFailure = mock(HttpClient.class);
        respond(httpFailure, response(503, "indisponible"));
        var unavailable = new GoogleDriveStorageService(URL, SECRET, mapper, httpFailure);
        var httpError = assertThrows(IllegalStateException.class,
                () -> unavailable.obtenerCv("drive:cv-1"));
        assertTrue(httpError.getMessage().contains("HTTP 503"));

        HttpClient bridgeFailure = mock(HttpClient.class);
        respond(bridgeFailure, response(200, "{\"ok\":false,\"message\":\"Carpeta no autorizada\"}"));
        var failed = new GoogleDriveStorageService(URL, SECRET, mapper, bridgeFailure);
        assertEquals("Carpeta no autorizada", assertThrows(IllegalStateException.class,
                () -> failed.obtenerCv("drive:cv-1")).getMessage());
    }

    @Test
    void validaContenidoDescargadoYParametrosDelPuente() throws Exception {
        HttpClient empty = mock(HttpClient.class);
        respond(empty, response(200, "{\"ok\":true,\"base64\":\"\"}"));
        var service = new GoogleDriveStorageService(URL, SECRET, mapper, empty);
        assertTrue(assertThrows(IllegalStateException.class,
                () -> service.obtenerCv("drive:cv-1")).getMessage().contains("contenido del CV"));
        assertThrows(IllegalArgumentException.class, () -> service.obtenerCv("drive:../secreto"));

        var missingUrl = new GoogleDriveStorageService("", SECRET, mapper, mock(HttpClient.class));
        assertTrue(assertThrows(IllegalStateException.class, () -> missingUrl.obtenerCv("drive:cv-1"))
                .getMessage().contains("GOOGLE_DRIVE_BRIDGE_URL"));
        var malformedUrl = new GoogleDriveStorageService("https://example.com/exec", SECRET, mapper, mock(HttpClient.class));
        assertTrue(assertThrows(IllegalStateException.class, () -> malformedUrl.obtenerCv("drive:cv-1"))
                .getMessage().contains("URL /exec"));
        var missingSecret = new GoogleDriveStorageService(URL, "short", mapper, mock(HttpClient.class));
        assertTrue(assertThrows(IllegalStateException.class, () -> missingSecret.obtenerCv("drive:cv-1"))
                .getMessage().contains("BRIDGE_SECRET"));
    }

    @Test
    void validaPesoTipoYCoincidenciaDeExtensionAntesDeEnviar() {
        var service = new GoogleDriveStorageService(URL, SECRET, mapper, mock(HttpClient.class));
        assertThrows(IllegalArgumentException.class, () -> service.subirCv("candidatos", 1L, "Eva", null));
        byte[] largeFile = new byte[10 * 1024 * 1024 + 1];
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.subirCv("candidatos", 1L, "Eva",
                new MockMultipartFile("cv", "cv.pdf", "application/pdf", largeFile)))
                .getMessage().contains("10 MB"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.subirCv("candidatos", 1L, "Eva",
                new MockMultipartFile("cv", "cv.docx", "application/pdf", new byte[]{1})))
                .getMessage().contains("coincide"));
        assertThrows(IllegalArgumentException.class, () -> service.subirCv("candidatos", 1L, "Eva",
                new MockMultipartFile("cv", "sin-extension", "application/pdf", new byte[]{1})));
    }

    private void respond(HttpClient client, HttpResponse<String>... responses) throws Exception {
        AtomicInteger index = new AtomicInteger();
        doAnswer(invocation -> responses[Math.min(index.getAndIncrement(), responses.length - 1)])
                .when(client).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @SuppressWarnings("unchecked")
    private HttpRequest capture(HttpClient client, int call) throws Exception {
        return captureAll(client).get(call);
    }

    private List<HttpRequest> captureAll(HttpClient client) throws Exception {
        var captor = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(client, atLeastOnce()).send(captor.capture(), any(HttpResponse.BodyHandler.class));
        return captor.getAllValues();
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> response(int status, String body) {
        return response(status, body, Map.of());
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> response(int status, String body, Map<String, List<String>> headers) {
        HttpResponse<String> result = mock(HttpResponse.class);
        when(result.statusCode()).thenReturn(status);
        when(result.body()).thenReturn(body);
        when(result.headers()).thenReturn(HttpHeaders.of(headers, (name, value) -> true));
        return result;
    }
}
