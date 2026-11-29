
package cl.aquachile.backend.controller;

import cl.aquachile.backend.dto.SolicitudEvaluacionDTO;
import cl.aquachile.backend.entity.LogEstadoSolicitud;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.LogEstadoSolicitudRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;
import cl.aquachile.backend.services.FeedbackIaService;
import cl.aquachile.backend.service.SolicitudEvaluacionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "Solicitudes de evaluación", description = "Seguimiento, entrevista e informe de evaluación psicolaboral.")
@SecurityRequirement(name = "AquaChileCookie")
public class SolicitudEvaluacionController {

    private final SolicitudEvaluacionRepository solicitudRepository;
    private final SolicitudEvaluacionService solicitudService;
    private final LogEstadoSolicitudRepository logRepository;
    private final FeedbackIaService feedbackIaService;

    public SolicitudEvaluacionController(
            SolicitudEvaluacionRepository solicitudRepository,
            SolicitudEvaluacionService solicitudService,
            LogEstadoSolicitudRepository logRepository,
            FeedbackIaService feedbackIaService) {
        this.solicitudRepository = solicitudRepository;
        this.solicitudService = solicitudService;
        this.logRepository = logRepository;
        this.feedbackIaService = feedbackIaService;
    }

    @GetMapping
    @Operation(summary = "Listar solicitudes")
    public List<SolicitudEvaluacionDTO> listarSolicitudes() {
        return solicitudRepository.findAll()
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar estado y guardar comentario de entrevista")
    public Map<String, Object> actualizarEstado(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarEstadoRequest request,
            Authentication authentication) {

        LogEstadoSolicitud log = solicitudService.actualizarEstado(
                id,
                request.estado(),
                request.comentarioEvaluador(),
                request.resultadoSeleccion(),
                authentication
        );

        Map<String, Object> respuesta = new java.util.HashMap<>();
        respuesta.put("mensaje", "Estado y comentario guardados.");
        respuesta.put("estado", request.estado());
        respuesta.put("resultadoSeleccion", log.getSolicitud().getResultadoSeleccion());
        respuesta.put("idLog", log.getIdLog());
        respuesta.put("estadoAnalisisIa", log.getEstadoAnalisisIa());
        return respuesta;
    }

    @PostMapping("/{id}/evaluaciones/{idLog}/feedback-ia")
    @Operation(summary = "Generar feedback asistido por IA", description = "La nota orienta al evaluador y no decide la contratación.")
    public Map<String, Object> generarFeedbackIa(@PathVariable Long id,
            @PathVariable Long idLog, Authentication authentication) {
        SolicitudEvaluacionService.ContextoAnalisis contexto =
                solicitudService.prepararAnalisis(id, idLog, authentication);
        try {
            FeedbackIaService.ResultadoAnalisis resultado = feedbackIaService.analizar(contexto);
            LogEstadoSolicitud actualizado = solicitudService.guardarResultadoAnalisis(
                    idLog, resultado.estado(), resultado.puntuacion(), resultado.resultado());
            return respuestaAnalisis(actualizado);
        } catch (Exception e) {
            Map<String, Object> error = Map.of("mensaje", e.getMessage() == null
                    ? "No fue posible generar el feedback." : e.getMessage());
            LogEstadoSolicitud actualizado = solicitudService.guardarResultadoAnalisis(
                    idLog, "ERROR", null, error);
            return respuestaAnalisis(actualizado);
        }
    }

    @GetMapping("/{id}/evaluaciones")
    @Operation(summary = "Consultar historial de evaluaciones y feedback")
    public List<EvaluacionHistorialDTO> listarEvaluaciones(@PathVariable Long id) {
        if (!solicitudRepository.existsById(id)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Solicitud no encontrada.");
        }
        return logRepository.findBySolicitudIdSolicitudOrderByFechaCambioDesc(id).stream()
                .map(log -> new EvaluacionHistorialDTO(log.getIdLog(),
                        log.getResponsable().getNombre(), log.getEstadoAnterior(), log.getEstadoNuevo(),
                        log.getFechaCambio(), log.getComentarioEvaluador(), log.getEstadoAnalisisIa(),
                        log.getPuntuacionIa(), log.getResultadoIa()))
                .toList();
    }

    private Map<String, Object> respuestaAnalisis(LogEstadoSolicitud log) {
        return Map.of("idLog", log.getIdLog(), "estadoAnalisisIa", log.getEstadoAnalisisIa(),
                "puntuacionIa", log.getPuntuacionIa() == null ? "" : log.getPuntuacionIa(),
                "resultadoIa", log.getResultadoIa() == null ? Map.of() : log.getResultadoIa());
    }

    private SolicitudEvaluacionDTO convertirADTO(
            SolicitudEvaluacion solicitud) {

        Long idCandidato = solicitud.getCandidato() != null
                ? solicitud.getCandidato().getIdCandidato()
                : null;

        String nombreCandidato = solicitud.getCandidato() != null
                ? solicitud.getCandidato().getNombre()
                : null;

        String nombreResponsable = solicitud.getResponsable() != null
                ? solicitud.getResponsable().getNombre()
                : null;

        return new SolicitudEvaluacionDTO(
                solicitud.getIdSolicitud(),
                idCandidato,
                nombreCandidato,
                nombreResponsable,
                solicitud.getCargo(),
                solicitud.getFamiliaCargo(),
                solicitud.getFechaSolicitud(),
                solicitud.getEstado(),
                solicitud.getObservaciones(),
                solicitud.getResultadoSeleccion()
        );
    }

    public record ActualizarEstadoRequest(@NotBlank String estado,
            @NotBlank @Size(max = 5000) String comentarioEvaluador,
            String resultadoSeleccion) { }

    public record EvaluacionHistorialDTO(Long id, String nombreEvaluador,
            String estadoAnterior, String estadoNuevo, java.time.OffsetDateTime fechaCambio,
            String comentarioEvaluador, String estadoAnalisisIa,
            java.math.BigDecimal puntuacionIa, Map<String, Object> resultadoIa) {
    }
}
