package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.repository.OfertaLaboralRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OfertaLaboralService {

    private final OfertaLaboralRepository repository;
    private final CatalogoCargosService catalogoCargos;

    public OfertaLaboralService(OfertaLaboralRepository repository, CatalogoCargosService catalogoCargos) {
        this.repository = repository;
        this.catalogoCargos = catalogoCargos;
    }

    @Transactional(readOnly = true)
    public List<OfertaLaboral> listarAdministracion(Authentication authentication) {
        validarAdministrador(authentication);
        return repository.findAllByOrderByFechaPublicacionDescIdOfertaDesc();
    }

    @Transactional(readOnly = true)
    public List<OfertaLaboral> listarPublicadas() {
        return repository.findAllByPublicadaTrueOrderByFechaPublicacionDescIdOfertaDesc();
    }

    @Transactional
    public OfertaLaboral crear(OfertaLaboral oferta, Authentication authentication) {
        validarAdministrador(authentication);
        completarYValidar(oferta);
        return repository.save(oferta);
    }

    @Transactional
    public OfertaLaboral actualizar(Long id, OfertaLaboral datos, Authentication authentication) {
        validarAdministrador(authentication);
        OfertaLaboral oferta = buscar(id);
        copiarCampos(datos, oferta);
        completarYValidar(oferta);
        return repository.save(oferta);
    }

    @Transactional
    public OfertaLaboral cambiarPublicacion(Long id, boolean publicada, Authentication authentication) {
        validarAdministrador(authentication);
        OfertaLaboral oferta = buscar(id);
        oferta.setPublicada(publicada);
        return repository.save(oferta);
    }

    @Transactional
    public void eliminar(Long id, Authentication authentication) {
        validarAdministrador(authentication);
        repository.delete(buscar(id));
    }

    private OfertaLaboral buscar(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la oferta laboral."));
    }

    private void completarYValidar(OfertaLaboral oferta) {
        if (oferta.getCargo() == null || oferta.getCargo().isBlank()
                || oferta.getFamiliaCargo() == null || oferta.getFamiliaCargo().isBlank()
                || oferta.getUbicacion() == null || oferta.getUbicacion().isBlank()
                || oferta.getModalidad() == null || oferta.getModalidad().isBlank()
                || oferta.getDescripcion() == null || oferta.getDescripcion().isBlank()
                || oferta.getFunciones() == null || oferta.getFunciones().isBlank()
                || oferta.getRequisitos() == null || oferta.getRequisitos().isBlank()
                || oferta.getBeneficios() == null || oferta.getBeneficios().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Completa todos los campos obligatorios de la oferta.");
        }
        if (!List.of("PRESENCIAL", "HIBRIDA", "REMOTA").contains(oferta.getModalidad())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La modalidad no es válida.");
        }
        catalogoCargos.validar(oferta.getFamiliaCargo(), oferta.getCargo());
        if (oferta.getCupos() == null || oferta.getCupos() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los cupos deben ser al menos 1.");
        }
        if (oferta.getFechaPublicacion() == null) {
            oferta.setFechaPublicacion(LocalDate.now());
        }
        if (oferta.getRentaMinima() != null && oferta.getRentaMaxima() != null
                && oferta.getRentaMinima().compareTo(oferta.getRentaMaxima()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La renta mínima no puede superar la renta máxima.");
        }
    }

    private void copiarCampos(OfertaLaboral desde, OfertaLaboral hacia) {
        hacia.setCargo(desde.getCargo());
        hacia.setFamiliaCargo(desde.getFamiliaCargo());
        hacia.setUbicacion(desde.getUbicacion());
        hacia.setModalidad(desde.getModalidad());
        hacia.setFechaPublicacion(desde.getFechaPublicacion());
        hacia.setCupos(desde.getCupos());
        hacia.setDescripcion(desde.getDescripcion());
        hacia.setFunciones(desde.getFunciones());
        hacia.setRequisitos(desde.getRequisitos());
        hacia.setBeneficios(desde.getBeneficios());
        hacia.setRentaMinima(desde.getRentaMinima());
        hacia.setRentaMaxima(desde.getRentaMaxima());
    }

    private void validarAdministrador(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un administrador puede gestionar ofertas laborales.");
        }
    }
}
