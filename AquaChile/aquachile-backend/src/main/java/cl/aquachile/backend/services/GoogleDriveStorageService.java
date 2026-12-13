package cl.aquachile.backend.services;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class GoogleDriveStorageService {
    private static final long MAX_CV_SIZE = 10L * 1024L * 1024L;
    private static final String PDF = "application/pdf";
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Pattern SAFE_FILE_ID = Pattern.compile("[a-zA-Z0-9_-]+");

    private final String bridgeUrl;
    private final String bridgeSecret;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Autowired
    public GoogleDriveStorageService(
            @Value("${google.drive.bridge-url:}") String bridgeUrl,
            @Value("${google.drive.bridge-secret:}") String bridgeSecret,
            ObjectMapper objectMapper) {
        this(bridgeUrl, bridgeSecret, objectMapper, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
    }

    GoogleDriveStorageService(String bridgeUrl, String bridgeSecret,
            ObjectMapper objectMapper, HttpClient httpClient) {
        this.bridgeUrl = bridgeUrl == null ? "" : bridgeUrl.trim();
        this.bridgeSecret = bridgeSecret == null ? "" : bridgeSecret.trim();
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    public boolean esRutaDrive(String ruta) {
        return ruta != null && ruta.startsWith("drive:");
    }

    public String subirCv(String area, Long id, String nombre, MultipartFile archivo) {
        validarArchivo(archivo);
        String contentType = archivo.getContentType();
        String extension = nombreExtension(archivo.getOriginalFilename());
        String nombreSeguro = normalizarNombre(nombre);
        String nombreArchivo = "CV_" + nombreSeguro + extension;

        Map<String, Object> request = new HashMap<>();
        request.put("action", "upload");
        request.put("secret", obtenerSecreto());
        request.put("area", "candidatos".equals(area) ? "candidatos" : "postulaciones");
        request.put("id", id);
        request.put("name", nombre);
        request.put("fileName", nombreArchivo);
        request.put("mimeType", contentType);
        try {
            request.put("base64", Base64.getEncoder().encodeToString(archivo.getBytes()));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo del CV.", e);
        }

        JsonNode result = enviar(request);
        String fileId = result.path("fileId").asText("");
        if (fileId.isBlank() || !SAFE_FILE_ID.matcher(fileId).matches()) {
            throw new IllegalStateException("Google Drive no devolvió un identificador de archivo válido.");
        }
        return "drive:" + fileId + "|" + nombreArchivo;
    }

    public byte[] obtenerCv(String ruta) {
        String fileId = extraerId(ruta);
        JsonNode result = enviar(Map.of(
                "action", "download",
                "secret", obtenerSecreto(),
                "fileId", fileId));
        String base64 = result.path("base64").asText("");
        if (base64.isBlank()) {
            throw new IllegalStateException("Google Drive no devolvió el contenido del CV.");
        }
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Google Drive devolvió un archivo inválido.", e);
        }
    }

    private JsonNode enviar(Map<String, Object> payload) {
        if (bridgeUrl.isBlank()) {
            throw new IllegalStateException("Falta GOOGLE_DRIVE_BRIDGE_URL en el .env del backend.");
        }
        if (!bridgeUrl.startsWith("https://script.google.com/macros/s/")
                || !bridgeUrl.endsWith("/exec")) {
            throw new IllegalStateException("GOOGLE_DRIVE_BRIDGE_URL debe ser la URL /exec de Apps Script.");
        }
        try {
            String body = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder(URI.create(bridgeUrl))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() >= 300 && response.statusCode() < 400) {
                String location = response.headers().firstValue("location")
                        .orElseThrow(() -> new IllegalStateException("Apps Script no entregó la respuesta de Drive."));
                URI destination = URI.create(bridgeUrl).resolve(location);
                response = httpClient.send(HttpRequest.newBuilder(destination)
                                .timeout(Duration.ofSeconds(90)).GET().build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Apps Script respondió con HTTP " + response.statusCode() + ".");
            }

            JsonNode result = objectMapper.readTree(response.body());
            if (!result.path("ok").asBoolean(false)) {
                String message = result.path("message").asText("La operación de Google Drive falló.");
                throw new IllegalStateException(message);
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la conexión con Google Drive.", e);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo conectar con Google Drive.", e);
        }
    }

    private String obtenerSecreto() {
        if (bridgeSecret.length() < 64) {
            throw new IllegalStateException("Falta GOOGLE_DRIVE_BRIDGE_SECRET válido en el .env del backend.");
        }
        return bridgeSecret;
    }

    private void validarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debe adjuntar un CV.");
        }
        if (archivo.getSize() > MAX_CV_SIZE) {
            throw new IllegalArgumentException("El CV no puede superar los 10 MB.");
        }
        String type = archivo.getContentType();
        if (!PDF.equalsIgnoreCase(type) && !DOCX.equalsIgnoreCase(type)) {
            throw new IllegalArgumentException("Solo se permiten archivos PDF o DOCX.");
        }
        String extension = nombreExtension(archivo.getOriginalFilename());
        if ((PDF.equalsIgnoreCase(type) && !".pdf".equals(extension))
                || (DOCX.equalsIgnoreCase(type) && !".docx".equals(extension))) {
            throw new IllegalArgumentException("El tipo de archivo no coincide con su extensión.");
        }
    }

    private String nombreExtension(String originalName) {
        if (originalName == null || originalName.lastIndexOf('.') < 0) {
            throw new IllegalArgumentException("El archivo no tiene una extensión válida.");
        }
        String extension = originalName.substring(originalName.lastIndexOf('.')).toLowerCase();
        if (!".pdf".equals(extension) && !".docx".equals(extension)) {
            throw new IllegalArgumentException("Solo se permiten archivos PDF o DOCX.");
        }
        return extension;
    }

    private String extraerId(String ruta) {
        if (!esRutaDrive(ruta)) {
            throw new IllegalArgumentException("La ruta del CV en Google Drive no es válida.");
        }
        String fileId = ruta.substring("drive:".length());
        int separator = fileId.indexOf('|');
        if (separator >= 0) fileId = fileId.substring(0, separator);
        if (!SAFE_FILE_ID.matcher(fileId).matches()) {
            throw new IllegalArgumentException("El identificador del CV en Google Drive no es válido.");
        }
        return fileId;
    }

    private String normalizarNombre(String nombre) {
        String normalized = java.text.Normalizer.normalize(
                nombre == null ? "postulante" : nombre, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return normalized.isBlank() ? "postulante" : normalized;
    }
}
