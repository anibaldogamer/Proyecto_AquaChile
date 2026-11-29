package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.PostulacionPublica;
import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.entity.Candidato;
import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.CandidatoRepository;
import cl.aquachile.backend.repository.OfertaLaboralRepository;
import cl.aquachile.backend.repository.PostulacionPublicaRepository;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;
import cl.aquachile.backend.service.NuevaPostulacionEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import org.springframework.security.core.Authentication;

@Service
public class PostulacionPublicaService {

    private final PostulacionPublicaRepository postulacionRepository;
    private final CvStorageService storageService;
    private final ApplicationEventPublisher eventPublisher;
    private final OfertaLaboralRepository ofertaRepository;
    private final CandidatoRepository candidatoRepository;
    private final SolicitudEvaluacionRepository solicitudRepository;
    private final ResponsableRepository responsableRepository;

    
    public PostulacionPublicaService(
            PostulacionPublicaRepository postulacionRepository,
            CvStorageService storageService,
            ApplicationEventPublisher eventPublisher,
            OfertaLaboralRepository ofertaRepository,
            CandidatoRepository candidatoRepository,
            SolicitudEvaluacionRepository solicitudRepository,
            ResponsableRepository responsableRepository) {

        this.postulacionRepository = postulacionRepository;
        this.storageService = storageService;
        this.eventPublisher = eventPublisher;
        this.ofertaRepository = ofertaRepository;
        this.candidatoRepository = candidatoRepository;
        this.solicitudRepository = solicitudRepository;
        this.responsableRepository = responsableRepository;
    }

    public Map<String, Long> obtenerEstadisticas(Authentication authentication) {
        validarAnalistaOAdministrador(authentication);
        Map<String, Long> estadisticas = new HashMap<>();
        estadisticas.put("total", postulacionRepository.count());
        estadisticas.put("pendientes", postulacionRepository.countByEstado("PENDIENTE"));
        return estadisticas;
    }

    @Transactional(readOnly = true)
    public Page<PostulacionPublica> listar(Pageable pageable, Authentication authentication) {
        validarAnalistaOAdministrador(authentication);
        return postulacionRepository.findAllByEstadoOrderByFechaPostulacionDesc("PENDIENTE", pageable);
    }

    @Transactional(readOnly = true)
    public ArchivoPostulacion obtenerCv(Long idPostulacion, Authentication authentication) {
        validarAnalistaOAdministrador(authentication);
        PostulacionPublica postulacion = postulacionRepository.findById(idPostulacion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontró la postulación externa."));
        String ruta = postulacion.getCvPath();
        if (ruta == null || ruta.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Esta postulación no tiene un CV disponible.");
        }
        boolean pdf = ruta.toLowerCase().endsWith(".pdf");
        return new ArchivoPostulacion(storageService.obtenerCvPostulacion(ruta),
                pdf ? "application/pdf" : "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "CV_postulacion_" + idPostulacion + (pdf ? ".pdf" : ".docx"));
    }

    public record ArchivoPostulacion(byte[] contenido, String tipoContenido, String nombreArchivo) { }

    @Transactional
    public ResultadoRevision revisar(Long idPostulacion, String decision, String comentario,
            Authentication authentication) {
        validarAnalistaOAdministrador(authentication);
        if (!List.of("ACEPTADA", "RECHAZADA").contains(decision)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La decisión debe ser ACEPTADA o RECHAZADA.");
        }
        if (comentario != null && comentario.trim().length() > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El comentario no puede superar los 5.000 caracteres.");
        }

        PostulacionPublica postulacion = postulacionRepository.findById(idPostulacion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontró la postulación externa."));
        if (!"PENDIENTE".equals(postulacion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Esta postulación ya fue revisada.");
        }

        Responsable responsable = responsableRepository.findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontró el responsable autenticado."));
        String comentarioNormalizado = comentario == null || comentario.isBlank()
                ? null : comentario.trim();
        postulacion.setEstado(decision);
        postulacion.setObservacionesRevision(comentarioNormalizado);
        postulacion.setIdResponsableRevision(responsable.getIdResponsable());
        postulacion.setFechaRevision(OffsetDateTime.now());

        Long idSolicitud = null;
        Long idCandidato = null;
        if ("ACEPTADA".equals(decision)) {
            if (postulacion.getCvPath() == null || postulacion.getCvPath().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No se puede aceptar la postulación porque no tiene un CV disponible.");
            }
            Candidato candidato = new Candidato();
            candidato.setNombre(postulacion.getNombre());
            candidato.setCorreo(postulacion.getCorreo());
            candidato.setTelefono(postulacion.getTelefono());
            candidato.setCvPath(postulacion.getCvPath());
            candidato.setFechaCreacion(OffsetDateTime.now());
            candidato = candidatoRepository.save(candidato);

            SolicitudEvaluacion solicitud = new SolicitudEvaluacion();
            solicitud.setCandidato(candidato);
            solicitud.setResponsable(responsable);
            solicitud.setCargo(postulacion.getCargo());
            solicitud.setFamiliaCargo(postulacion.getFamiliaCargo());
            solicitud.setFechaSolicitud(LocalDate.now());
            solicitud.setEstado("Pendiente");
            solicitud.setObservaciones(comentarioNormalizado);
            solicitud = solicitudRepository.save(solicitud);

            postulacion.setIdCandidato(candidato.getIdCandidato());
            idCandidato = candidato.getIdCandidato();
            idSolicitud = solicitud.getIdSolicitud();
        }

        postulacionRepository.save(postulacion);
        return new ResultadoRevision(postulacion.getEstado(), idCandidato, idSolicitud);
    }

    public record ResultadoRevision(String estado, Long idCandidato, Long idSolicitud) { }

    private void validarAnalistaOAdministrador(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().startsWith("ROLE_ANALISTA"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo administración o el analista pueden revisar postulaciones externas.");
        }
    }

    @Transactional
    public PostulacionPublica registrarPostulacion(
            String nombre,
            String correo,
            String telefono,
            Long idOferta,
            MultipartFile cvFile) {

        OfertaLaboral oferta = ofertaRepository.findById(idOferta)
                .filter(OfertaLaboral::isPublicada)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La oferta seleccionada ya no está disponible."));

        if (nombre == null || nombre.isBlank()
                || correo == null || correo.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe completar todos los campos obligatorios.");
        }

        PostulacionPublica postulacion = new PostulacionPublica();

        postulacion.setNombre(nombre.trim());
        postulacion.setCorreo(correo.trim());
        postulacion.setTelefono(
                telefono == null ? null : telefono.trim());
        postulacion.setFamiliaCargo(oferta.getFamiliaCargo());
        postulacion.setCargo(oferta.getCargo());
        postulacion.setOferta(oferta);
        postulacion.setEstado("PENDIENTE");
        postulacion.setFechaPostulacion(OffsetDateTime.now());

        PostulacionPublica postulacionGuardada =
                postulacionRepository.save(postulacion);

        String rutaCv = storageService.subirCvPostulacion(
                postulacionGuardada.getIdPostulacion(),
                postulacionGuardada.getNombre(),
                cvFile
        );

        postulacionGuardada.setCvPath(rutaCv);

        PostulacionPublica resultado = postulacionRepository.save(postulacionGuardada);
        eventPublisher.publishEvent(new NuevaPostulacionEvent(
                resultado.getIdPostulacion(), resultado.getNombre(),
                resultado.getFamiliaCargo(), resultado.getCargo(),
                resultado.getFechaPostulacion()));

        return resultado;
    
    }


}
