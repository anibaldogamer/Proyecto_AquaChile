
package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.LogEstadoSolicitud;
import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.LogEstadoSolicitudRepository;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;

@Service
public class SolicitudEvaluacionService {

    private final SolicitudEvaluacionRepository solicitudRepository;
    private final ResponsableRepository responsableRepository;
    private final LogEstadoSolicitudRepository logRepository;

    public SolicitudEvaluacionService(
            SolicitudEvaluacionRepository solicitudRepository,
            ResponsableRepository responsableRepository,
            LogEstadoSolicitudRepository logRepository) {
        this.solicitudRepository = solicitudRepository;
        this.responsableRepository = responsableRepository;
        this.logRepository = logRepository;
    }

    @Transactional
    public LogEstadoSolicitud actualizarEstado(
            Long idSolicitud,
            String nuevoEstado,
            String comentarioEvaluador,
            String resultadoSeleccion,
            Authentication authentication) {

        validarEvaluador(authentication);

        List<String> estadosPermitidos =
                List.of("Pendiente", "En proceso", "Finalizada");

        if (!estadosPermitidos.contains(nuevoEstado)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El estado indicado no es válido."
            );
        }

        if (comentarioEvaluador == null || comentarioEvaluador.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El comentario o resumen de la entrevista es obligatorio.");
        }
        if (comentarioEvaluador.trim().length() > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El comentario no puede superar los 5.000 caracteres.");
        }

        SolicitudEvaluacion solicitud = solicitudRepository.findById(idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Solicitud no encontrada."
                ));

        Responsable responsable = responsableRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Responsable no encontrado."
                ));

        String estadoAnterior = solicitud.getEstado();

        if (estadoAnterior.equals(nuevoEstado)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La solicitud ya tiene ese estado."
            );
        }

        if ("Finalizada".equals(nuevoEstado)) {
            if (resultadoSeleccion == null
                    || !List.of("SELECCIONADO", "NO_SELECCIONADO").contains(resultadoSeleccion)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Al finalizar, debes indicar si el candidato fue seleccionado.");
            }
            solicitud.setResultadoSeleccion(resultadoSeleccion);
        } else {
            solicitud.setResultadoSeleccion(null);
        }

        solicitud.setEstado(nuevoEstado);
        solicitudRepository.save(solicitud);

        LogEstadoSolicitud log = new LogEstadoSolicitud();
        log.setSolicitud(solicitud);
        log.setResponsable(responsable);
        log.setEstadoAnterior(estadoAnterior);
        log.setEstadoNuevo(nuevoEstado);
        log.setFechaCambio(OffsetDateTime.now());
        log.setComentarioEvaluador(comentarioEvaluador.trim());
        log.setEstadoAnalisisIa("PENDIENTE");

        return logRepository.save(log);
    }

    @Transactional
    public ContextoAnalisis prepararAnalisis(Long idSolicitud, Long idLog, Authentication authentication) {
        validarEvaluador(authentication);
        LogEstadoSolicitud log = logRepository
                .findWithContextByIdLogAndSolicitudIdSolicitud(idLog, idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontró el cambio de estado para esta solicitud."));
        if ("COMPLETADA".equals(log.getEstadoAnalisisIa())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este cambio ya tiene un análisis. Consulta el historial para verlo.");
        }
        log.setEstadoAnalisisIa("ANALIZANDO");
        log.setPuntuacionIa(null);
        log.setResultadoIa(null);
        logRepository.save(log);

        SolicitudEvaluacion solicitud = log.getSolicitud();
        return new ContextoAnalisis(idSolicitud, idLog, log.getComentarioEvaluador(),
                solicitud.getCargo(), solicitud.getFamiliaCargo(),
                solicitud.getCandidato().getNombre(), solicitud.getCandidato().getCvPath());
    }

    @Transactional
    public LogEstadoSolicitud guardarResultadoAnalisis(Long idLog, String estado,
            BigDecimal puntuacion, Map<String, Object> resultado) {
        LogEstadoSolicitud log = logRepository.findById(idLog)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Registro de evaluación no encontrado."));
        log.setEstadoAnalisisIa(estado);
        log.setPuntuacionIa(puntuacion);
        log.setResultadoIa(resultado);
        return logRepository.save(log);
    }

    private void validarEvaluador(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_EVALUADOR"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un evaluador puede modificar el estado o analizar una entrevista.");
        }
    }

    public record ContextoAnalisis(Long idSolicitud, Long idLog, String comentario,
            String cargo, String familiaCargo, String nombreCandidato, String cvPath) { }
}
