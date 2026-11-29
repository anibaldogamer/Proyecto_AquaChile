package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.service.OfertaLaboralService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/ofertas")
@Tag(name = "Ofertas laborales", description = "Consulta pública y administración de ofertas.")
public class OfertaLaboralController {

    private final OfertaLaboralService service;

    public OfertaLaboralController(OfertaLaboralService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar ofertas publicadas", description = "Endpoint público para el portal de oportunidades.")
    public List<OfertaDTO> listarPublicadas() {
        return service.listarPublicadas().stream().map(this::aDTO).toList();
    }

    @GetMapping("/admin")
    @Operation(summary = "Listar ofertas para administración")
    @SecurityRequirement(name = "AquaChileCookie")
    public List<OfertaDTO> listarAdministracion(Authentication authentication) {
        return service.listarAdministracion(authentication).stream().map(this::aDTO).toList();
    }

    @PostMapping
    @Operation(summary = "Crear oferta laboral")
    @SecurityRequirement(name = "AquaChileCookie")
    public OfertaDTO crear(@Valid @RequestBody OfertaRequest request, Authentication authentication) {
        return aDTO(service.crear(request.aEntidad(), authentication));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar oferta laboral")
    @SecurityRequirement(name = "AquaChileCookie")
    public OfertaDTO actualizar(@PathVariable Long id, @Valid @RequestBody OfertaRequest request,
            Authentication authentication) {
        return aDTO(service.actualizar(id, request.aEntidad(), authentication));
    }

    @PatchMapping("/{id}/publicacion")
    @Operation(summary = "Publicar o despublicar oferta")
    @SecurityRequirement(name = "AquaChileCookie")
    public OfertaDTO cambiarPublicacion(@PathVariable Long id, @RequestParam boolean publicada,
            Authentication authentication) {
        return aDTO(service.cambiarPublicacion(id, publicada, authentication));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar oferta")
    @SecurityRequirement(name = "AquaChileCookie")
    public void eliminar(@PathVariable Long id, Authentication authentication) {
        service.eliminar(id, authentication);
    }

    private OfertaDTO aDTO(OfertaLaboral oferta) {
        return new OfertaDTO(oferta.getIdOferta(), oferta.getCargo(), oferta.getFamiliaCargo(),
                oferta.getUbicacion(), oferta.getModalidad(), oferta.getFechaPublicacion(), oferta.getCupos(),
                oferta.getDescripcion(), oferta.getFunciones(), oferta.getRequisitos(), oferta.getBeneficios(),
                oferta.getRentaMinima(), oferta.getRentaMaxima(), oferta.isPublicada());
    }

    public record OfertaRequest(String cargo, String familiaCargo, String ubicacion, String modalidad,
            LocalDate fechaPublicacion, Integer cupos, String descripcion, String funciones,
            String requisitos, String beneficios, BigDecimal rentaMinima, BigDecimal rentaMaxima,
            boolean publicada) {
        OfertaLaboral aEntidad() {
            OfertaLaboral oferta = new OfertaLaboral();
            oferta.setCargo(cargo);
            oferta.setFamiliaCargo(familiaCargo);
            oferta.setUbicacion(ubicacion);
            oferta.setModalidad(modalidad);
            oferta.setFechaPublicacion(fechaPublicacion);
            oferta.setCupos(cupos);
            oferta.setDescripcion(descripcion);
            oferta.setFunciones(funciones);
            oferta.setRequisitos(requisitos);
            oferta.setBeneficios(beneficios);
            oferta.setRentaMinima(rentaMinima);
            oferta.setRentaMaxima(rentaMaxima);
            oferta.setPublicada(publicada);
            return oferta;
        }
    }

    public record OfertaDTO(Long idOferta, String cargo, String familiaCargo, String ubicacion,
            String modalidad, LocalDate fechaPublicacion, Integer cupos, String descripcion,
            String funciones, String requisitos, String beneficios, BigDecimal rentaMinima,
            BigDecimal rentaMaxima, boolean publicada) { }
}
