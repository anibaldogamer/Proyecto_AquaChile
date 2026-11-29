
package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.PostulacionPublica;
import cl.aquachile.backend.service.PostulacionPublicaService;

import java.util.HashMap;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
@RestController
@RequestMapping("/api/postulaciones-publicas")
@Tag(name = "Postulaciones públicas", description = "Recepción y revisión de postulaciones al portal de empleo.")
public class PostulacionPublicaController {

    private final PostulacionPublicaService postulacionService;

    public PostulacionPublicaController(
            PostulacionPublicaService postulacionService) {
        this.postulacionService = postulacionService;
    }

    @GetMapping("/estadisticas")
    @Operation(summary = "Consultar estadísticas de postulaciones")
    @SecurityRequirement(name = "AquaChileCookie")
    public Map<String, Long> obtenerEstadisticas(Authentication authentication) {
        return postulacionService.obtenerEstadisticas(authentication);
    }

    @GetMapping
    @Operation(summary = "Listar postulaciones pendientes")
    @SecurityRequirement(name = "AquaChileCookie")
    public PaginaPostulaciones listarPostulaciones(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano,
            Authentication authentication) {
        if (pagina < 0 || tamano < 1 || tamano > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La página o el tamaño solicitado no son válidos.");
        }
        Page<PostulacionPublica> resultados = postulacionService.listar(
                PageRequest.of(pagina, tamano), authentication);
        List<PostulacionDTO> elementos = resultados.getContent().stream()
                .map(postulacion -> new PostulacionDTO(postulacion.getIdPostulacion(),
                        postulacion.getNombre(), postulacion.getCorreo(), postulacion.getTelefono(),
                        postulacion.getFamiliaCargo(), postulacion.getCargo(),
                        postulacion.getFechaPostulacion(), postulacion.getEstado(),
                        postulacion.getCvPath() != null && !postulacion.getCvPath().isBlank()))
                .toList();
        return new PaginaPostulaciones(elementos, resultados.getNumber(),
                resultados.getTotalPages(), resultados.getTotalElements());
    }

    @GetMapping("/{id}/cv")
    @Operation(summary = "Recuperar CV de una postulación")
    @SecurityRequirement(name = "AquaChileCookie")
    public ResponseEntity<byte[]> obtenerCv(@PathVariable Long id, Authentication authentication) {
        PostulacionPublicaService.ArchivoPostulacion archivo = postulacionService.obtenerCv(id, authentication);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.tipoContenido()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + archivo.nombreArchivo() + "\"")
                .body(archivo.contenido());
    }

    @PatchMapping("/{id}/revision")
    @Operation(summary = "Aceptar o rechazar una postulación")
    @SecurityRequirement(name = "AquaChileCookie")
    public RevisionResponse revisarPostulacion(@PathVariable Long id,
            @Valid @RequestBody RevisionRequest request, Authentication authentication) {
        PostulacionPublicaService.ResultadoRevision resultado = postulacionService.revisar(
                id, request.decision(), request.comentario(), authentication);
        return new RevisionResponse(resultado.estado(), resultado.idCandidato(), resultado.idSolicitud());
    }

    public record RevisionRequest(
            @NotBlank @Pattern(regexp = "ACEPTADA|RECHAZADA") String decision,
            @Size(max = 5000) String comentario) { }

    public record RevisionResponse(String estado, Long idCandidato, Long idSolicitud) { }

    public record PostulacionDTO(Long id, String nombre, String correo, String telefono,
            String familiaCargo, String cargo, java.time.OffsetDateTime fechaPostulacion,
            String estado, boolean tieneCv) { }

    public record PaginaPostulaciones(List<PostulacionDTO> elementos, int pagina,
            int totalPaginas, long totalElementos) { }

    @PostMapping(consumes = "multipart/form-data")
    @Operation(summary = "Enviar postulación pública", description = "Endpoint público; recibe los datos y el CV de una oferta publicada.")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearPostulacion(
            @RequestParam String nombre,
            @RequestParam String correo,
            @RequestParam(required = false) String telefono,
            @RequestParam Long idOferta,
            @RequestParam("cvFile") MultipartFile cvFile) {

        try {
            PostulacionPublica postulacion = postulacionService.registrarPostulacion(
                    nombre,
                    correo,
                    telefono,
                    idOferta,
                    cvFile
            );
            return Map.of("mensaje", "Postulación recibida correctamente.",
                    "idPostulacion", postulacion.getIdPostulacion(),
                    "idOferta", postulacion.getOferta().getIdOferta());

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }


}
